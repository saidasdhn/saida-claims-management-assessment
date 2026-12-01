package com.saida.claims.claims;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;

public record ClaimSummary(
        Long id,
        ClaimType type,
        Market market,
        String currency,
        BigDecimal claimedAmount,
        ClaimStatus status,
        String assignedOfficer,
        Instant submittedAt
) {
    public ClaimSummary {
        claimedAmount = claimedAmount.setScale(Currency.getInstance(currency).getDefaultFractionDigits());
    }
}
