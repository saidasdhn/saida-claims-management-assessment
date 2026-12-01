package com.saida.claims.claims;

import java.net.URI;
import java.security.Principal;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ClaimController {
    private final ClaimService claims;

    ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @PostMapping(path = "/claims", consumes = "application/json")
    ResponseEntity<ClaimDetails> submit(@Valid @RequestBody SubmitClaim request, Principal claimant) {
        ClaimDetails result = claims.submit(request, claimant.getName());
        return ResponseEntity.created(URI.create("/api/claims/" + result.claim().id())).body(result);
    }

    @GetMapping("/claims")
    List<ClaimSummary> ownClaims(Principal claimant) {
        return claims.ownClaims(claimant.getName());
    }

    @GetMapping("/claims/{id}")
    ClaimDetails details(@PathVariable long id, HttpServletRequest request) {
        if (request.isUserInRole("OFFICER")) {
            return claims.officerDetails(id);
        }
        return claims.claimantDetails(id, request.getUserPrincipal().getName());
    }

    @GetMapping("/officer/claims")
    List<ClaimSummary> officerQueue() {
        return claims.officerQueue();
    }

    @PostMapping("/officer/claims/{id}/pickup")
    ClaimDetails pickUp(@PathVariable long id, Principal officer) {
        return claims.pickUp(id, officer.getName());
    }
}
