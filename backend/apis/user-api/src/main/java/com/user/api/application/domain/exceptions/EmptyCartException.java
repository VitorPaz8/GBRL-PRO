package com.user.api.application.domain.exceptions;

public class EmptyCartException extends RuntimeException {
    public EmptyCartException() {
        super("The cart must contain at least one item");
    }
}
