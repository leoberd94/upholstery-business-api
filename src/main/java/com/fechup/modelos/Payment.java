package com.fechup.modelos;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class Payment {
    // ==========================================
    // IDENTIFICACIÓN
    // ==========================================
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // RELACIÓN CON INVOICE
    // ==========================================
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    // ==========================================
    // DATOS DEL PAGO
    // ==========================================
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount; // Monto del pago

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod paymentMethod; // SQUARE

    @Column(nullable = false)
    private LocalDateTime paymentDate; // Fecha en que se realizó el pago

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.COMPLETED; // PENDING, COMPLETED, FAILED, REFUNDED

    // ==========================================
    // INFORMACIÓN DE SQUARE
    // ==========================================
    @Column(length = 100, unique = true)
    private String transactionId; // ID del pago en Square (ej: "sq_0_abc123")

    @Column(length = 100)
    private String orderId; // ID de la orden en Square

    @Column(length = 100)
    private String receiptUrl; // URL del recibo de Square

    @Column(length = 50)
    private String cardBrand; // VISA, MASTERCARD, AMEX, etc.

    @Column(length = 4)
    private String last4; // Últimos 4 dígitos de la tarjeta

    // ==========================================
    // INFORMACIÓN ADICIONAL
    // ==========================================
    @Column(length = 100)
    private String reference; // Número de referencia/comprobante interno

    @Column(columnDefinition = "TEXT")
    private String notes; // Notas adicionales sobre el pago

    @Column(length = 100)
    private String createdBy; // Usuario/sistema que registró el pago

    // ==========================================
    // AUDITORÍA
    // ==========================================
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt; // Cuándo se registró en el sistema

    @Column
    private LocalDateTime updatedAt; // Última actualización

    // ==========================================
    // LIFECYCLE CALLBACKS
    // ==========================================
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        // Si no se especifica paymentDate, usar la fecha actual
        if (paymentDate == null) {
            paymentDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ==========================================
    // MÉTODOS DE NEGOCIO
    // ==========================================

    /**
     * Verifica si el pago fue exitoso
     */
    public boolean isSuccessful() {
        return status == PaymentStatus.COMPLETED;
    }

    /**
     * Verifica si el pago está pendiente
     */
    public boolean isPending() {
        return status == PaymentStatus.PENDING;
    }

    /**
     * Verifica si el pago falló
     */
    public boolean isFailed() {
        return status == PaymentStatus.FAILED;
    }

    /**
     * Verifica si el pago fue reembolsado
     */
    public boolean isRefunded() {
        return status == PaymentStatus.REFUNDED;
    }

    /**
     * Marca el pago como completado
     */
    public void markAsCompleted() {
        this.status = PaymentStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marca el pago como fallido
     */
    public void markAsFailed(String reason) {
        this.status = PaymentStatus.FAILED;
        if (this.notes == null) {
            this.notes = "Failed: " + reason;
        } else {
            this.notes += "\nFailed: " + reason;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marca el pago como reembolsado
     */
    public void markAsRefunded(String refundId) {
        this.status = PaymentStatus.REFUNDED;
        if (this.notes == null) {
            this.notes = "Refunded. Refund ID: " + refundId;
        } else {
            this.notes += "\nRefunded. Refund ID: " + refundId;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Agrega una nota al pago
     */
    public void addNote(String note) {
        if (this.notes == null) {
            this.notes = note;
        } else {
            this.notes += "\n" + note;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Verifica si el pago fue procesado por Square
     */
    public boolean isSquarePayment() {
        return this.transactionId != null && this.transactionId.startsWith("sq_");
    }

    /**
     * Obtiene información resumida de la tarjeta
     */
    public String getCardInfo() {
        if (cardBrand != null && last4 != null) {
            return cardBrand + " ending in " + last4;
        }
        return "N/A";
    }

    /**
     * Valida que el monto sea positivo
     */
    public void validateAmount() {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }
    }

    /**
     * Valida que el pago tenga una factura asociada
     */
    public void validateInvoice() {
        if (invoice == null) {
            throw new IllegalArgumentException("Payment must be associated with an invoice");
        }
    }

    /**
     * Valida todos los campos requeridos
     */
    public void validate() {
        validateAmount();
        validateInvoice();

        if (paymentMethod == null) {
            throw new IllegalArgumentException("Payment method is required");
        }

        if (paymentDate == null) {
            throw new IllegalArgumentException("Payment date is required");
        }
    }
}

