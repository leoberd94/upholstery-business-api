package com.fechup.modelos;

public enum EstimateStatus {
    DRAFT,          // Borrador, aún no enviado
    SENT,           // Enviado al cliente
    VIEWED,         // Cliente lo vio/abrió
    ACCEPTED,       // Cliente lo aceptó
    REJECTED,       // Cliente lo rechazó
    EXPIRED,        // Expiró (pasó la fecha de expiración)
    CONVERTED
}
