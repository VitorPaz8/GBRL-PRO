package com.user.api.application.domain.model;

import com.user.api.application.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public class User {
    private final UUID id;
    private final String nome;
    private final String email;
    private final UserStatus status;
    private final Instant criadoEm;
    private final Instant atualizadoEm;
    private final Cart carrinho;

    public User(
            UUID id,
            String nome,
            String email,
            UserStatus status,
            Instant criadoEm,
            Instant atualizadoEm,
            Cart carrinho) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.status = status;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        this.carrinho = carrinho;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Cart getCarrinho() {
        return carrinho;
    }
    public String getNormalizeEmail() {
        return this.email.trim().toLowerCase(Locale.ROOT);
    }
}
