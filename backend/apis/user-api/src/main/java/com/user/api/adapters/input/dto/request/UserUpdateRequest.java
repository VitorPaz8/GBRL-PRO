package com.user.api.adapters.input.dto.request;

import com.user.api.application.domain.enums.UserStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(min = 1, max = 120) String nome,
        @Email @Size(min = 1, max = 254) String email,
        UserStatus status,
        @Valid CartUpdateRequest carrinho
){}