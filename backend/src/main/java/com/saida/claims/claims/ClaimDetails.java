package com.saida.claims.claims;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ClaimDetails(
        ClaimSummary claim,
        String description,
        String claimant,
        List<HistoryEntry> history,
        InformationRequest pendingInformationRequest,
        Decision decision
) {
    public record HistoryEntry(ClaimStatus status, String actor, Instant occurredAt, String note) {}

    public record InformationRequest(int requestId, String message) {}

    public record Decision(String reason, BigDecimal settlementAmount) {}
}
