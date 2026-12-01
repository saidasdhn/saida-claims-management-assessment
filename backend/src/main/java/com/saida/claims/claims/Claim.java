package com.saida.claims.claims;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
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

    @Column(length = 2000)
    private String decisionReason;

    @Column(precision = 14, scale = 2)
    private BigDecimal settlementAmount;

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
        transitionTo(ClaimStatus.SUBMITTED, claimant, submittedAt, null);
    }

    void pickUp(String officer) {
        if (status != ClaimStatus.SUBMITTED) {
            throw new ClaimConflictException("Only a submitted claim can be picked up.");
        }
        assignedOfficer = officer;
        transitionTo(ClaimStatus.UNDER_REVIEW, officer, Instant.now(), null);
    }

    void requireAssignedOfficer(String officer) {
        if (!officer.equals(assignedOfficer)) {
            throw new ClaimAccessException();
        }
    }

    boolean isOwnedBy(String claimant) {
        return this.claimant.equals(claimant);
    }

    void requestInformation(String officer, String message) {
        requireStatus(ClaimStatus.UNDER_REVIEW);
        transitionTo(ClaimStatus.AWAITING_INFORMATION, officer, Instant.now(), message.strip());
    }

    void respondToInformation(String claimant, int requestId, String message) {
        requireStatus(ClaimStatus.AWAITING_INFORMATION);
        if (requestId != history.size()) {
            throw new ClaimConflictException("The response must reference the current information request.");
        }
        transitionTo(ClaimStatus.UNDER_REVIEW, claimant, Instant.now(), message.strip());
    }

    void reject(String officer, String reason) {
        requireStatus(ClaimStatus.UNDER_REVIEW);
        decisionReason = reason.strip();
        transitionTo(ClaimStatus.REJECTED, officer, Instant.now(), decisionReason);
    }

    void decideSettlement(String officer, BigDecimal amount, String reason) {
        requireStatus(ClaimStatus.UNDER_REVIEW);
        if (amount.stripTrailingZeros().scale() > currencyScale()) {
            throw new IllegalArgumentException("settlementAmount has too many decimal places for the claim currency.");
        }
        if (amount.compareTo(claimedAmount) > 0) {
            throw new IllegalArgumentException("settlementAmount cannot exceed claimedAmount.");
        }
        settlementAmount = amount;
        decisionReason = reason.strip();
        transitionTo(ClaimStatus.SETTLEMENT_DECIDED, officer, Instant.now(), decisionReason);
    }

    private void requireStatus(ClaimStatus expected) {
        if (status != expected) {
            throw new ClaimConflictException("This action requires claim status " + expected + ".");
        }
    }

    private int currencyScale() {
        return Currency.getInstance(currency).getDefaultFractionDigits();
    }

    private void transitionTo(ClaimStatus nextStatus, String actor, Instant occurredAt, String note) {
        status = nextStatus;
        history.add(new StatusEvent(nextStatus, actor, occurredAt, note));
    }

    ClaimSummary summary() {
        return new ClaimSummary(id, type, market, currency, claimedAmount, status, assignedOfficer, submittedAt);
    }

    ClaimDetails details() {
        var pendingRequest = status == ClaimStatus.AWAITING_INFORMATION
                ? new ClaimDetails.InformationRequest(history.size(), history.getLast().note()) : null;
        var decision = decisionReason == null ? null : new ClaimDetails.Decision(decisionReason,
                settlementAmount == null ? null : settlementAmount.setScale(currencyScale()));
        return new ClaimDetails(summary(), description, claimant,
                history.stream()
                        .map(event -> new ClaimDetails.HistoryEntry(
                                event.status(), event.actor(), event.occurredAt(), event.note()))
                        .toList(), pendingRequest, decision);
    }
}
