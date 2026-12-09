package com.fechup.modelos;

public enum EmailStatus {
    PENDING,        // Pendiente de envío
    SENT,           // Enviado exitosamente
    OPENED,         // Email abierto por el destinatario
    CLICKED,        // Usuario hizo click en algún enlace
    BOUNCED,        // Email rebotó (dirección inválida)
    FAILED          // Falló el envío
}
