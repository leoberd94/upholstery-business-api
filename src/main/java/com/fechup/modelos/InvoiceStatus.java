package com.fechup.modelos;

public enum InvoiceStatus {
    DRAFT("Borrador"),
    SENT("Enviado"),
    VIEWED("Visto"),
    PENDING("Pendiente"),
    PARTIALLY_PAID("Pagado Parcialmente"),
    PAID("Pagado"),
    OVERDUE("Vencido"),
    CANCELLED("Cancelado");

    private final String displayName;

    InvoiceStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
