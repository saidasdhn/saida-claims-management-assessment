export const MARKETS = [
    { code: 'MALAYSIA', label: 'Malaysia', currency: 'MYR' },
    { code: 'SINGAPORE', label: 'Singapore', currency: 'SGD' },
    { code: 'THAILAND', label: 'Thailand', currency: 'THB' },
    { code: 'INDONESIA', label: 'Indonesia', currency: 'IDR' },
    { code: 'PHILIPPINES', label: 'Philippines', currency: 'PHP' },
    { code: 'VIETNAM', label: 'Vietnam', currency: 'VND' },
] as const;

export const STATUS_LABELS = {
    SUBMITTED: 'Submitted',
    UNDER_REVIEW: 'Under review',
    AWAITING_INFORMATION: 'Awaiting information',
    REJECTED: 'Rejected',
    SETTLEMENT_DECIDED: 'Settlement decided',
};

export type DemoUser = 'claimant' | 'officer';
export type ClaimStatus = keyof typeof STATUS_LABELS;
export type ClaimType = 'MOTOR' | 'PROPERTY';
export type Market = typeof MARKETS[number]['code'];

export interface ClaimSubmission {
    type: ClaimType;
    market: Market;
    claimedAmount: number | null;
    description: string;
}

export interface ClaimSummary extends Omit<ClaimSubmission, 'description' | 'claimedAmount'> {
    id: number;
    currency: string;
    claimedAmount: number;
    status: ClaimStatus;
    assignedOfficer: string | null;
    submittedAt: string;
}

export interface ClaimDetails {
    claim: ClaimSummary;
    description: string;
    claimant: string;
    history: { status: ClaimStatus; actor: string; occurredAt: string; note: string | null }[];
    pendingInformationRequest: { requestId: number; message: string } | null;
    decision: { reason: string; settlementAmount: number | null } | null;
}

export interface OfficerDashboard {
    unassignedClaims: ClaimSummary[];
    countsByStatus: Record<ClaimStatus, number>;
    assignedOpenCountsByOfficer: Record<string, number>;
    myAssignedOpenClaims: ClaimSummary[];
    completedDecisions: { total: number; settlements: number; rejections: number };
    outstandingClaimedAmountsByCurrency: Record<string, number>;
}

export type ClaimAction =
    | { type: 'pickup' }
    | { type: 'information-requests'; body: { message: string } }
    | { type: 'information-responses'; body: { requestId: number; message: string } }
    | { type: 'settlement'; body: { settlementAmount: number; reason: string } }
    | { type: 'rejection'; body: { reason: string } };

export function marketLabel(code: Market): string {
    return MARKETS.find(market => market.code === code)!.label;
}
