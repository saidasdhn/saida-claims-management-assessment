import { CurrencyPipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { ClaimSummary, marketLabel, STATUS_LABELS } from './claim.models';

@Component({
    selector: 'app-claim-list',
    imports: [CurrencyPipe],
    template: `
        @if (claims().length) {
            <ul class="claim-list">
                @for (claim of claims(); track claim.id) {
                    <li>
                        <button type="button" class="claim-row" [disabled]="busy()"
                                [attr.aria-current]="claim.id === selectedId() ? 'true' : null"
                                (click)="openClaim.emit(claim.id)">
                            <span><strong>Claim #{{ claim.id }}</strong><small>{{ marketLabel(claim.market) }} · {{ claim.type === 'MOTOR' ? 'Motor' : 'Property' }}</small></span>
                            <span>{{ statusLabels[claim.status] }}<small>{{ claim.claimedAmount | currency:claim.currency:'code' }}</small></span>
                        </button>
                    </li>
                }
            </ul>
        } @else {
            <p class="muted">{{ emptyMessage() }}</p>
        }
    `,
})
export class ClaimListComponent {
    readonly claims = input.required<ClaimSummary[]>();
    readonly emptyMessage = input.required<string>();
    readonly selectedId = input<number>();
    readonly busy = input(false);
    readonly openClaim = output<number>();
    readonly statusLabels = STATUS_LABELS;
    readonly marketLabel = marketLabel;
}
