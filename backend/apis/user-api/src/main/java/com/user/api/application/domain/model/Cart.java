package com.user.api.application.domain.model;

import java.util.List;

public class Cart {
    private final List<CartItem> itens;

    public Cart(List<CartItem> itens) {
        this.itens = List.copyOf(itens);
    }

    public List<CartItem> getItens() {
        return itens;
    }
}
