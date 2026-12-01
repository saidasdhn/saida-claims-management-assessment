package com.saida.claims.claims;

import java.time.Instant;
import java.util.List;

public record ClaimDetails(
        ClaimSummary claim,
        String description,
        String claimant,
        List<HistoryEntry> history
) {
    public record HistoryEntry(ClaimStatus status, String actor, Instant occurredAt) {}
}
