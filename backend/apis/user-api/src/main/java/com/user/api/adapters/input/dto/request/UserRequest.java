package com.user.api.adapters.input.dto.request;

import com.user.api.adapters.input.dto.CartDto;
import com.user.api.application.domain.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        UserStatus status,
        CartDto carrinho
) {}