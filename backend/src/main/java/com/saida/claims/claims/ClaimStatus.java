package com.saida.claims.claims;

public enum ClaimStatus {
    SUBMITTED, UNDER_REVIEW, AWAITING_INFORMATION, REJECTED, SETTLEMENT_DECIDED;

    boolean isOpen() {
        return this == SUBMITTED || this == UNDER_REVIEW || this == AWAITING_INFORMATION;
    }
}
