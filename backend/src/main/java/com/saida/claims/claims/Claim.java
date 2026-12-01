package com.saida.claims.claims;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "claims", indexes = @Index(columnList = "claimant, id"))
class Claim {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Market market;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal claimedAmount;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private String claimant;

    private String assignedOfficer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    @Column(nullable = false)
    private Instant submittedAt;

    @ElementCollection
    @CollectionTable(name = "claim_status_history", joinColumns = @JoinColumn(name = "claim_id"))
    @OrderColumn(name = "event_order")
    private List<StatusEvent> history = new ArrayList<>();

    protected Claim() {}

    Claim(SubmitClaim request, String claimant) {
        this.type = request.type();
        this.market = request.market();
        this.currency = market.currency().getCurrencyCode();
        this.claimedAmount = request.claimedAmount();
        this.description = request.description().strip();
        this.claimant = claimant;
        this.submittedAt = Instant.now();
        transitionTo(ClaimStatus.SUBMITTED, claimant, submittedAt);
    }

    void pickUp(String officer) {
        if (status != ClaimStatus.SUBMITTED) {
            throw new ClaimConflictException("Only a submitted claim can be picked up.");
        }
        assignedOfficer = officer;
        transitionTo(ClaimStatus.UNDER_REVIEW, officer, Instant.now());
    }

    private void transitionTo(ClaimStatus nextStatus, String actor, Instant occurredAt) {
        status = nextStatus;
        history.add(new StatusEvent(nextStatus, actor, occurredAt));
    }

    ClaimSummary summary() {
        return new ClaimSummary(id, type, market, currency,
                claimedAmount.setScale(market.currency().getDefaultFractionDigits()),
                status, assignedOfficer, submittedAt);
    }

    ClaimDetails details() {
        return new ClaimDetails(summary(), description, claimant,
                history.stream()
                        .map(event -> new ClaimDetails.HistoryEntry(event.status(), event.actor(), event.occurredAt()))
                        .toList());
    }
}
