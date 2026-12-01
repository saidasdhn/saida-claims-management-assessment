import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ClaimAction, ClaimDetails, DemoUser, marketLabel, STATUS_LABELS } from './claim.models';

@Component({
    selector: 'app-claim-detail',
    imports: [CurrencyPipe, DatePipe, FormsModule],
    templateUrl: './claim-detail.component.html',
})
export class ClaimDetailComponent {
    readonly details = input.required<ClaimDetails>();
    readonly user = input.required<DemoUser>();
    readonly busy = input(false);
    readonly act = output<ClaimAction>();
    readonly statusLabels = STATUS_LABELS;
    readonly marketLabel = marketLabel;
    readonly canReview = computed(() => {
        const claim = this.details().claim;
        return this.user() === 'officer' && claim.assignedOfficer === this.user() && claim.status === 'UNDER_REVIEW';
    });

    message = '';
    decisionType: 'settlement' | 'rejection' = 'settlement';
    settlementAmount: number | null = null;
    reason = '';

    sendDecision(): void {
        const reason = this.reason.trim();
        if (!reason) return;
        if (this.decisionType === 'rejection') {
            this.act.emit({ type: 'rejection', body: { reason } });
        } else if (this.settlementAmount !== null) {
            this.act.emit({ type: 'settlement', body: { settlementAmount: this.settlementAmount, reason } });
        }
    }
}
