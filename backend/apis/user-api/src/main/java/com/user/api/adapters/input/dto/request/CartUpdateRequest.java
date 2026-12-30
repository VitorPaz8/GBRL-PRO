package com.user.api.adapters.input.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CartUpdateRequest(@NotNull @Valid List<CartItemUpdateRequest> itens) {
}
