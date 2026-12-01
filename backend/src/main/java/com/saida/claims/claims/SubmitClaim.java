package com.saida.claims.claims;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SubmitClaim(
        @NotNull ClaimType type,
        @NotNull Market market,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal claimedAmount,
        @NotBlank @Size(max = 2000) String description
) {}
