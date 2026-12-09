package com.fechup.modelos;

public enum PaymentMethod {
    /**
     * SQUARE - Pago procesado a través de Square
     * (Incluye tarjetas de crédito, débito, Apple Pay, Google Pay, etc.)
     */
    SQUARE("Square Payment");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}