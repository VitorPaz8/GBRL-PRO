package com.user.api.adapters.input.dto.response;

import com.user.api.adapters.input.dto.CartDto;
import com.user.api.application.domain.model.Cart;
import com.user.api.application.domain.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String nome,
        String email,
        UserStatus status,
        Instant criadoEm,
        Instant atualizadoEm,
        CartDto carrinho) {
}