package com.user.api.adapters.input.dto;

import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.model.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String nome,
        String email,
        UserStatus status,
        Instant criadoEm,
        Instant atualizadoEm,
        Cart carrinho) {
}
