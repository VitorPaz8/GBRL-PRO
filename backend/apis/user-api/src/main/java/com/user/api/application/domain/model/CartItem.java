package com.user.api.application.domain.model;

import java.time.Instant;
import java.util.UUID;

public class CartItem {
    private final UUID produtoId;
    private final int quantidade;
    private final Instant criadoEm;
    private final Instant atualizadoEm;

    public CartItem(UUID produtoId, int quantidade, Instant criadoEm, Instant atualizadoEm) {
        this.produtoId = produtoId;
        this.quantidade = quantidade;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    public UUID getProdutoId() {
        return produtoId;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
