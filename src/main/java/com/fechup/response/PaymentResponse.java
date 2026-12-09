package com.fechup.response;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {

    // Identificación
    private Long id;
    private Long invoiceId;
    private String invoiceNumber;

    // Datos del pago
    private BigDecimal amount;
    private String paymentMethod;           // "SQUARE"
    private String paymentMethodDisplay;     // "Square Payment"
    private LocalDateTime paymentDate;

    // Estado
    private String status;                   // "COMPLETED"
    private String statusDisplay;            // "Completado"

    // Información de Square
    private String transactionId;
    private String orderId;
    private String receiptUrl;

    // ✅ AGREGAR ESTOS CAMPOS
    private String cardBrand;                // "VISA", "MASTERCARD", etc.
    private String last4;                    // "4242" (últimos 4 dígitos)
    private String cardInfo;                 // "VISA ending in 4242"

    // Información adicional
    private String reference;
    private String notes;
    private String createdBy;

    // Auditoría
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}