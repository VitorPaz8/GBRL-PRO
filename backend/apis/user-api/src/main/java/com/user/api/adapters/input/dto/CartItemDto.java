package com.user.api.adapters.input.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

public record CartItemDto(
        @NotNull
        UUID produtoId,
        @Positive
        int quantidade,
        double sequencia,
        Instant adicionadoEm,
        Instant atualizadoEm
){}