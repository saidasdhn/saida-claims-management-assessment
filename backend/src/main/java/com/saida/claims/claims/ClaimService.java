package com.saida.claims.claims;

import java.util.List;
import java.util.NoSuchElementException;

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
        return claims.findById(id).orElseThrow(NoSuchElementException::new).details();
    }

    @Transactional
    ClaimDetails pickUp(long id, String officer) {
        Claim claim = claims.findForUpdate(id).orElseThrow(NoSuchElementException::new);
        claim.pickUp(officer);
        return claim.details();
    }
}
