package com.saida.claims.claims;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

final class ClaimActions {
    private ClaimActions() {}

    record RequestInformation(@NotBlank @Size(max = 2000) String message) {}

    record RespondToInformation(
            @NotNull @Positive Integer requestId,
            @NotBlank @Size(max = 2000) String message
    ) {}

    record Reject(@NotBlank @Size(max = 2000) String reason) {}

    record Settle(
            @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal settlementAmount,
            @NotBlank @Size(max = 2000) String reason
    ) {}
}
