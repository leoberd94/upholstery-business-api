package com.fechup.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoicePaymentResponse {

    // Información de la factura
    private Long invoiceId;
    private String invoiceNumber;
    private String customerName;
    private String customerEmail;

    // Montos
    private BigDecimal totalAmount;          // Total de la factura
    private BigDecimal paidAmount;           // Cuánto se ha pagado
    private BigDecimal remainingAmount;      // Cuánto falta por pagar
    private BigDecimal paymentPercentage;    // Porcentaje pagado (ej: 60.00 para 60%)

    // Estado
    private String status;                   // "PENDING", "PARTIALLY_PAID", "PAID"
    private String statusDisplay;            // "Pagado Parcialmente"

    // Fechas
    private LocalDate issueDate;
    private LocalDate dueDate;
    private Boolean isOverdue;

    // Historial de pagos
    private Integer paymentCount;            // Cantidad de pagos realizados
    private List<PaymentResponse> payments;  // Lista de todos los pagos

    // Último pago
    private LocalDateTime lastPaymentDate;
    private BigDecimal lastPaymentAmount;
}
