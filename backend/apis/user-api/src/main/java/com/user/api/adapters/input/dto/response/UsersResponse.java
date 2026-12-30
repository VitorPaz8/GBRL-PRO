package com.user.api.adapters.input.dto.response;

import com.user.api.application.domain.enums.UserStatus;

import java.time.Instant;

public record UsersResponse(
        String email,
        UserStatus status,
        Instant criadoEm,
        Instant atualizadoEm
){}