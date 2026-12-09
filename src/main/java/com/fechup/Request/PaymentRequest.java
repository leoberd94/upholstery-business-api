package com.fechup.Request;
import com.fechup.modelos.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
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
public class PaymentRequest {

    @NotNull(message = "Invoice ID is required")
    private Long invoiceId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    // Información de Square (cuando viene del webhook o checkout)
    private String transactionId;      // ID del pago en Square
    private String orderId;             // ID de la orden en Square
    private String receiptUrl;          // URL del recibo
    private String cardBrand;           // VISA, MASTERCARD, etc.
    private String last4;               // Últimos 4 dígitos

    // Información adicional
    private String reference;           // Número de comprobante interno
    private String notes;               // Notas sobre el pago
    private String createdBy;           // Usuario que registra (o "system" para webhooks)

    // Fecha del pago (opcional, si no se envía usa la fecha actual)
    private LocalDateTime paymentDate;
}