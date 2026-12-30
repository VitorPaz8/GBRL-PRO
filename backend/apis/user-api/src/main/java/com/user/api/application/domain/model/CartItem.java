package com.user.api.application.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class CartItem {
    private final UUID produtoId;
    private final int quantidade;
    private final double sequencia;
    private final Instant adicionadoEm;
    private final Instant atualizadoEm;

    public CartItem(
            UUID produtoId,
            int quantidade,
            double sequencia,
            Instant adicionadoEm,
            Instant atualizadoEm) {
        this.produtoId = Objects.requireNonNull(produtoId);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Item quantity must be positive");
        }
        this.quantidade = quantidade;
        this.sequencia = sequencia;
        this.adicionadoEm = adicionadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    public static CartItem requested(UUID produtoId, int quantidade) {
        return new CartItem(produtoId, quantidade, 0, null, null);
    }

    public static CartItem requested(UUID produtoId, int quantidade, double sequencia) {
        return new CartItem(produtoId, quantidade, sequencia, null, null);
    }

    CartItem withTracking(double newSequence, Instant addedAt, Instant updatedAt) {
        return new CartItem(produtoId, quantidade, newSequence, addedAt, updatedAt);
    }

    boolean hasSequence() {
        return sequencia > 0;
    }

    boolean hasSequence(double sequence) {
        return Double.compare(sequencia, sequence) == 0;
    }

    boolean matchesProduct(CartItem other) {
        return produtoId.equals(other.produtoId);
    }

    CartItem updatedFrom(CartItem existingItem, double fallbackSequence, Instant updatedAt) {
        double sequence = existingItem.hasSequence()
                ? existingItem.sequencia
                : fallbackSequence;
        Instant addedAt = existingItem.adicionadoEm == null
                ? updatedAt
                : existingItem.adicionadoEm;
        return withTracking(sequence, addedAt, updatedAt);
    }

    public UUID getProdutoId() {
        return produtoId;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public double getSequencia() {
        return sequencia;
    }

    public Instant getAdicionadoEm() {
        return adicionadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
