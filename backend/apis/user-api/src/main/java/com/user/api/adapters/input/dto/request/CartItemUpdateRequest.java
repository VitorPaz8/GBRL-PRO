package com.user.api.adapters.input.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record CartItemUpdateRequest(
        @NotNull UUID produtoId,
        @Positive int quantidade,
        @Positive Double sequencia
) {
}
