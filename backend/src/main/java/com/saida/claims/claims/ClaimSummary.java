package com.saida.claims.claims;

import java.math.BigDecimal;
import java.time.Instant;

public record ClaimSummary(
        Long id,
        ClaimType type,
        Market market,
        String currency,
        BigDecimal claimedAmount,
        ClaimStatus status,
        String assignedOfficer,
        Instant submittedAt
) {}
