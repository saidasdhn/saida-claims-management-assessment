import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ClaimAction, ClaimDetails, ClaimSubmission, ClaimSummary, DemoUser, OfficerDashboard } from './claim.models';

interface CsrfToken {
    headerName: string;
    token: string;
}

interface ProblemDetails {
    detail?: string;
    errors?: { field: string; message: string }[];
}

@Injectable({ providedIn: 'root' })
export class ClaimsApi {
    private readonly http = inject(HttpClient);
    private authorization: string | null = null;
    private tail: Promise<void> = Promise.resolve();

    setCredentials(user: DemoUser, password: string): void {
        const bytes = new TextEncoder().encode(`${user}:${password}`);
        this.authorization = 'Basic ' + btoa(String.fromCharCode(...bytes));
    }

    clearCredentials(): void {
        this.authorization = null;
    }

    ownClaims(): Promise<ClaimSummary[]> {
        return this.read('/api/claims');
    }

    dashboard(): Promise<OfficerDashboard> {
        return this.read('/api/officer/dashboard');
    }

    claim(id: number): Promise<ClaimDetails> {
        return this.read(`/api/claims/${id}`);
    }

    submit(claim: ClaimSubmission): Promise<ClaimDetails> {
        return this.write('/api/claims', claim);
    }

    act(id: number, action: ClaimAction): Promise<ClaimDetails> {
        const prefix = action.type === 'information-responses' ? '/api/claims' : '/api/officer/claims';
        return this.write(`${prefix}/${id}/${action.type}`, 'body' in action ? action.body : null);
    }

    private read<T>(path: string): Promise<T> {
        // Read requests only need the explicit Basic header. Omit browser-managed
        // credentials so a 401 reaches the sign-in form without a browser auth prompt.
        return this.enqueue(headers => firstValueFrom(this.http.get<T>(path, { headers, credentials: 'omit' })));
    }

    private write<T>(path: string, body: object | null): Promise<T> {
        return this.enqueue(async headers => {
            // Basic authentication can rotate the token, so the fetch and write run together.
            const csrf = await firstValueFrom(this.http.get<CsrfToken>('/api/csrf', { headers }));
            return firstValueFrom(this.http.post<T>(path, body, {
                headers: headers.set(csrf.headerName, csrf.token),
            }));
        });
    }

    private enqueue<T>(request: (headers: HttpHeaders) => Promise<T>): Promise<T> {
        const authorization = this.authorization;
        const result = this.tail.then(() => {
            if (!authorization || authorization !== this.authorization) {
                throw new Error('Please sign in again.');
            }
            return request(new HttpHeaders({ Authorization: authorization }));
        });
        this.tail = result.then(() => undefined, () => undefined);
        return result;
    }
}

export function apiErrorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
        if (error.status === 401) {
            return 'Sign-in failed. Check your demo account and password, then try again.';
        }
        const problem = error.error as ProblemDetails | null;
        if (problem?.errors?.length) {
            return problem.errors.map(issue => `${issue.field} ${issue.message}`).join('. ') + '.';
        }
        if (problem?.detail) {
            return problem.detail;
        }
        if (error.status === 0 || error.status >= 500) {
            return 'The claims service is unavailable. Check that the local backend is running, then try again.';
        }
        return `The request could not be completed (HTTP ${error.status}).`;
    }
    return error instanceof Error ? error.message : 'The request could not be completed.';
}
