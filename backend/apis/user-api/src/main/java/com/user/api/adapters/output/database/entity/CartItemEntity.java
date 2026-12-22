package com.user.api.adapters.output.database.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemEntity {
    private String produtoId;
    private int quantidade;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
