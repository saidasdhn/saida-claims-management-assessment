package com.saida.claims.claims;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ClaimService {
    private final ClaimRepository claims;

    ClaimService(ClaimRepository claims) {
        this.claims = claims;
    }

    @Transactional
    ClaimDetails submit(SubmitClaim request, String claimant) {
        int fractionDigits = request.market().currency().getDefaultFractionDigits();
        if (request.claimedAmount().stripTrailingZeros().scale() > fractionDigits) {
            throw new IllegalArgumentException("claimedAmount has too many decimal places for the market currency.");
        }
        return claims.save(new Claim(request, claimant)).details();
    }

    List<ClaimSummary> ownClaims(String claimant) {
        return claims.findByClaimantOrderByIdDesc(claimant).stream().map(Claim::summary).toList();
    }

    List<ClaimSummary> officerQueue() {
        return claims.findByStatusOrderByIdAsc(ClaimStatus.SUBMITTED).stream().map(Claim::summary).toList();
    }

    ClaimDetails claimantDetails(long id, String claimant) {
        return claims.findByIdAndClaimant(id, claimant).orElseThrow(NoSuchElementException::new).details();
    }

    ClaimDetails officerDetails(long id) {
        return claims.findDetailsById(id).orElseThrow(NoSuchElementException::new).details();
    }

    @Transactional
    ClaimDetails pickUp(long id, String officer) {
        Claim claim = lockClaim(id);
        claim.pickUp(officer);
        return claim.details();
    }

    @Transactional
    ClaimDetails requestInformation(long id, String officer, ClaimActions.RequestInformation request) {
        Claim claim = lockAssignedClaim(id, officer);
        claim.requestInformation(officer, request.message());
        return claim.details();
    }

    @Transactional
    ClaimDetails respondToInformation(long id, String claimant, ClaimActions.RespondToInformation response) {
        Claim claim = lockClaim(id);
        if (!claim.isOwnedBy(claimant)) {
            throw new NoSuchElementException();
        }
        claim.respondToInformation(claimant, response.requestId(), response.message());
        return claim.details();
    }

    @Transactional
    ClaimDetails reject(long id, String officer, ClaimActions.Reject decision) {
        Claim claim = lockAssignedClaim(id, officer);
        claim.reject(officer, decision.reason());
        return claim.details();
    }

    @Transactional
    ClaimDetails settle(long id, String officer, ClaimActions.Settle decision) {
        Claim claim = lockAssignedClaim(id, officer);
        claim.decideSettlement(officer, decision.settlementAmount(), decision.reason());
        return claim.details();
    }

    OfficerDashboard dashboard(String officer) {
        Map<ClaimStatus, Long> counts = new EnumMap<>(ClaimStatus.class);
        for (ClaimStatus status : ClaimStatus.values()) {
            counts.put(status, 0L);
        }
        Map<String, Long> assignedCounts = new TreeMap<>();
        Map<String, BigDecimal> exposure = new TreeMap<>();
        List<ClaimSummary> unassigned = new ArrayList<>();
        List<ClaimSummary> myOpen = new ArrayList<>();
        for (ClaimSummary claim : claims.findDashboardClaims()) {
            counts.merge(claim.status(), 1L, Long::sum);
            if (!claim.status().isOpen()) {
                continue;
            }
            exposure.merge(claim.currency(), claim.claimedAmount(), BigDecimal::add);
            if (claim.assignedOfficer() == null) {
                unassigned.add(claim);
            } else {
                assignedCounts.merge(claim.assignedOfficer(), 1L, Long::sum);
                if (officer.equals(claim.assignedOfficer())) {
                    myOpen.add(claim);
                }
            }
        }
        long settlements = counts.get(ClaimStatus.SETTLEMENT_DECIDED);
        long rejections = counts.get(ClaimStatus.REJECTED);
        return new OfficerDashboard(unassigned, counts, assignedCounts, myOpen,
                new OfficerDashboard.CompletedDecisions(settlements + rejections, settlements, rejections), exposure);
    }

    private Claim lockClaim(long id) {
        return claims.findForUpdate(id).orElseThrow(NoSuchElementException::new);
    }

    private Claim lockAssignedClaim(long id, String officer) {
        Claim claim = lockClaim(id);
        claim.requireAssignedOfficer(officer);
        return claim;
    }
}
