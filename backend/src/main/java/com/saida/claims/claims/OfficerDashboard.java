package com.saida.claims.claims;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record OfficerDashboard(
        List<ClaimSummary> unassignedClaims,
        Map<ClaimStatus, Long> countsByStatus,
        Map<String, Long> assignedOpenCountsByOfficer,
        List<ClaimSummary> myAssignedOpenClaims,
        CompletedDecisions completedDecisions,
        Map<String, BigDecimal> outstandingClaimedAmountsByCurrency
) {
    public record CompletedDecisions(long total, long settlements, long rejections) {}
}
