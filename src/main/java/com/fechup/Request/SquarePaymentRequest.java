package com.fechup.Request;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO para crear pagos a través de Square
 * Usado cuando el cliente inicia un pago desde el frontend
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SquarePaymentRequest {

    @NotNull(message = "Invoice ID is required")
    private Long invoiceId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotBlank(message = "Source ID is required")
    private String sourceId;  // Token generado por Square Web SDK

    private String customerId;  // ID del cliente en Square (opcional)

    private String customerEmail;

    // Metadata adicional (opcional)
    private String description;
    private String note;

    // Para saber si es un pago parcial
    private Boolean isPartialPayment;
}
