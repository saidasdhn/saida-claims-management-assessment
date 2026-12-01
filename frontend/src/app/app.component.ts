import { CurrencyPipe, KeyValuePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ClaimDetailComponent } from './claim-detail.component';
import { ClaimListComponent } from './claim-list.component';
import { ClaimAction, ClaimDetails, ClaimSubmission, ClaimSummary, DemoUser, MARKETS, OfficerDashboard, STATUS_LABELS } from './claim.models';
import { apiErrorMessage, ClaimsApi } from './claims-api.service';

function emptyClaim(): ClaimSubmission {
    return { type: 'MOTOR', market: 'MALAYSIA', claimedAmount: null, description: '' };
}

@Component({
    selector: 'app-root',
    imports: [CurrencyPipe, KeyValuePipe, FormsModule, ClaimDetailComponent, ClaimListComponent],
    templateUrl: './app.component.html',
})
export class AppComponent {
    private readonly api = inject(ClaimsApi);
    readonly user = signal<DemoUser | null>(null);
    readonly busy = signal(false);
    readonly error = signal('');
    readonly notice = signal('');
    readonly claims = signal<ClaimSummary[]>([]);
    readonly selected = signal<ClaimDetails | null>(null);
    readonly dashboard = signal<OfficerDashboard | null>(null);
    readonly statuses = Object.entries(STATUS_LABELS).map(([status, label]) => ({
        status: status as keyof typeof STATUS_LABELS,
        label,
    }));
    readonly markets = MARKETS;
    readonly selectedId = computed(() => this.selected()?.claim.id);

    account: DemoUser = 'claimant';
    password = '';
    draft = emptyClaim();

    get currency(): string {
        return this.markets.find(market => market.code === this.draft.market)!.currency;
    }

    async signIn(): Promise<void> {
        await this.run(async () => {
            const account = this.account;
            this.api.setCredentials(account, this.password);
            try {
                await this.loadWorkspace(account);
                this.user.set(account);
            } finally {
                this.password = '';
                if (!this.user()) this.api.clearCredentials();
            }
        });
    }

    signOut(): void {
        this.api.clearCredentials();
        this.user.set(null);
        this.claims.set([]);
        this.dashboard.set(null);
        this.selected.set(null);
        this.error.set('');
        this.notice.set('');
        this.password = '';
        this.draft = emptyClaim();
    }

    async refresh(): Promise<void> {
        const user = this.user();
        if (!user) return;
        await this.run(async () => {
            await this.loadWorkspace(user);
            const id = this.selectedId();
            if (id !== undefined) this.selected.set(await this.api.claim(id));
        });
    }

    async openClaim(id: number): Promise<void> {
        await this.run(async () => this.selected.set(await this.api.claim(id)));
    }

    async submitClaim(): Promise<void> {
        await this.run(async () => {
            const details = await this.api.submit({ ...this.draft, description: this.draft.description.trim() });
            this.draft = emptyClaim();
            this.selected.set(details);
            this.notice.set(`Claim #${details.claim.id} submitted.`);
            await this.loadWorkspace('claimant');
        });
    }

    async act(action: ClaimAction): Promise<void> {
        const id = this.selectedId();
        const user = this.user();
        if (id === undefined || !user) return;
        await this.run(async () => {
            const details = await this.api.act(id, action);
            this.selected.set(details);
            this.notice.set(`Claim #${id} updated.`);
            await this.loadWorkspace(user);
        });
    }

    private async loadWorkspace(user: DemoUser): Promise<void> {
        if (user === 'claimant') {
            this.claims.set(await this.api.ownClaims());
        } else {
            this.dashboard.set(await this.api.dashboard());
        }
    }

    private async run(task: () => Promise<void>): Promise<void> {
        if (this.busy()) return;
        this.busy.set(true);
        this.error.set('');
        this.notice.set('');
        try {
            await task();
        } catch (error) {
            if (error instanceof HttpErrorResponse && error.status === 401 && this.user()) this.signOut();
            this.error.set(apiErrorMessage(error));
        } finally {
            this.busy.set(false);
        }
    }
}
