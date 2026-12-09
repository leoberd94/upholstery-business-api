package com.fechup.Request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO para generar un link de pago de Square
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SquareCheckoutRequest {

   @NotNull(message = "Invoice ID is required")
private Long invoiceId;

@NotNull(message = "Amount is required")
@DecimalMin(value = "0.01", message = "Amount must be greater than zero")
private BigDecimal amount;

private String description;  // "Invoice #INV-2024-001"

// URLs de redirección
private String successUrl;   // A dónde va después de pagar
private String cancelUrl;    // A dónde va si cancela

private String customerEmail;
}
