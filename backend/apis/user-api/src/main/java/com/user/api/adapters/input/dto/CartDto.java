package com.user.api.adapters.input.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CartDto(@NotEmpty @Valid List<CartItemDto> itens) {}