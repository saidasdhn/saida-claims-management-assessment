package com.saida.claims.claims;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
record StatusEvent(
        @Enumerated(EnumType.STRING) @Column(nullable = false) ClaimStatus status,
        @Column(nullable = false) String actor,
        @Column(nullable = false) Instant occurredAt,
        @Column(length = 2000) String note
) {}
