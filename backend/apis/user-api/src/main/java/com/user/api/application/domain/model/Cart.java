package com.user.api.application.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class Cart {
    private final List<CartItem> itens;

    public Cart(List<CartItem> itens) {
        this.itens = List.copyOf(itens);
    }

    public List<CartItem> getItens() {
        return itens;
    }

    public Cart replaceItems(List<CartItem> requestedItems) {
        Objects.requireNonNull(requestedItems);

        Instant now = Instant.now();
        List<CartItem> existingItems = List.copyOf(itens);
        List<CartItem> result = new java.util.ArrayList<>();

        for (CartItem requestedItem : requestedItems) {
            mergeRequestedItem(existingItems, result, requestedItem, now);
        }

        return new Cart(result);
    }

    private void mergeRequestedItem(
            List<CartItem> existingItems,
            List<CartItem> result,
            CartItem requestedItem,
            Instant now) {
        int existingIndex = findExistingIndex(existingItems, requestedItem);

        if (existingIndex >= 0) {
            updateExistingItem(existingItems, result, existingIndex, requestedItem, now);
        } else {
            addNewItem(result, requestedItem, now);
        }
    }

    private int findExistingIndex(List<CartItem> items, CartItem requestedItem) {
        if (requestedItem.hasSequence()) {
            int sequenceIndex = findIndexBySequence(items, requestedItem.getSequencia());
            if (sequenceIndex >= 0) {
                return sequenceIndex;
            }
        }

        return findIndexByProduct(items, requestedItem);
    }

    private int findIndexBySequence(List<CartItem> items, double sequence) {
        return java.util.stream.IntStream.range(0, items.size())
                .filter(index -> items.get(index).hasSequence(sequence))
                .findFirst()
                .orElse(-1);
    }

    private int findIndexByProduct(List<CartItem> items, CartItem requestedItem) {
        return java.util.stream.IntStream.range(0, items.size())
                .filter(index -> items.get(index).matchesProduct(requestedItem))
                .findFirst()
                .orElse(-1);
    }

    private void updateExistingItem(
            List<CartItem> existingItems,
            List<CartItem> result,
            int existingIndex,
            CartItem requestedItem,
            Instant now) {
        CartItem existingItem = existingItems.get(existingIndex);
        CartItem updatedItem = requestedItem.updatedFrom(existingItem, existingIndex + 1.0, now);
        result.add(updatedItem);
    }

    private void addNewItem(List<CartItem> items, CartItem requestedItem, Instant now) {
        double sequence = requestedItem.hasSequence()
                ? requestedItem.getSequencia()
                : items.size() + 1.0;
        items.add(requestedItem.withTracking(sequence, now, now));
    }
}
