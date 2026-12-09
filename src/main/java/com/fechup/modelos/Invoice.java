package com.fechup.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String invoiceNumber;

    @Column(nullable = false, unique = true, length = 100)
    private String trackingToken;

    @Column(unique = true, length = 100)
    private String publicPaymentToken;

    @Column
    private LocalDateTime paymentTokenExpiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estimate_id")
    private Estimate sourceEstimate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemOrder ASC")
    @Builder.Default
    private List<LineItem> lineItems = new ArrayList<>();

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal remainingAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal subtotalBeforeFee = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(columnDefinition = "TEXT")
    private String terms;

    private LocalDateTime sentAt;
    private LocalDateTime viewedAt;
    private LocalDateTime paidAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("paymentDate DESC")
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();

    @Column(name = "pending_order_id")
    private String pendingOrderId;

    // ==========================================
    // ✅ CAMBIO 1: @PrePersist - Solo inicializar
    // ==========================================
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        if (trackingToken == null) {
            trackingToken = UUID.randomUUID().toString();
        }
        if (publicPaymentToken == null) {
            publicPaymentToken = UUID.randomUUID().toString();
            paymentTokenExpiresAt = LocalDateTime.now().plusDays(90);
        }

        // ✅ Solo inicializar valores por defecto
        if (paidAmount == null) {
            paidAmount = BigDecimal.ZERO;
        }
        if (remainingAmount == null && total != null) {
            remainingAmount = total;
        }
    }

    // ==========================================
    // ✅ CAMBIO 2: @PreUpdate - NO calcular nada
    // ==========================================
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        // ✅ CRÍTICO: NO llamar a calculateRemainingAmount() ni calculateTotals()
        // Esos cálculos se hacen manualmente en los servicios
    }

    public boolean isPaymentTokenExpired() {
        return paymentTokenExpiresAt != null && LocalDateTime.now().isAfter(paymentTokenExpiresAt);
    }

    // ==========================================
    // ✅ CAMBIO 3: calculateTotals() - NO toca paidAmount ni remainingAmount
    // ==========================================
    /**
     * Calcula SOLO los totales basados en line items
     * NO modifica paidAmount ni remainingAmount
     */
    /**
     * ✅ MODIFICAR: Calcular totales CON processing fee incluido
     */
    public void calculateTotals() {
        if (lineItems == null || lineItems.isEmpty()) {
            subtotal = BigDecimal.ZERO;
            taxAmount = BigDecimal.ZERO;
            discountAmount = BigDecimal.ZERO;
            subtotalBeforeFee = BigDecimal.ZERO;
            total = BigDecimal.ZERO;
            return;
        }

        // 1. Calcular subtotal normal
        subtotal = lineItems.stream()
                .map(LineItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 2. Calcular tax
        taxAmount = lineItems.stream()
                .map(item -> {
                    BigDecimal itemSubtotal = item.getSubtotal();
                    BigDecimal itemTaxRate = item.getTaxRate() != null ? item.getTaxRate() : BigDecimal.ZERO;
                    return itemSubtotal.multiply(itemTaxRate.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 3. Calcular discount
        discountAmount = lineItems.stream()
                .map(item -> {
                    BigDecimal itemPrice = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
                    Integer itemQty = item.getQuantity() != null ? item.getQuantity() : 0;
                    BigDecimal itemDiscount = item.getDiscount() != null ? item.getDiscount() : BigDecimal.ZERO;
                    BigDecimal lineTotal = itemPrice.multiply(new BigDecimal(itemQty));
                    return lineTotal.multiply(itemDiscount.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        // 4. Total SIN processing fee (para referencia interna)
        subtotalBeforeFee = subtotal.add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // 5. Total mostrado al cliente (será modificado en el servicio)
        total = subtotalBeforeFee;
    }

    // ==========================================
    // ✅ CAMBIO 4: getRemainingAmount() - Solo devuelve el valor
    // ==========================================
    /**
     * Getter que devuelve remainingAmount sin recalcular
     */
    public BigDecimal getRemainingAmount() {
        if (remainingAmount == null) {
            return total != null ? total : BigDecimal.ZERO;
        }
        return remainingAmount;
    }

    // ==========================================
    // ✅ CAMBIO 5: Setters explícitos
    // ==========================================
    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount != null ? paidAmount : BigDecimal.ZERO;
    }

    public void setRemainingAmount(BigDecimal remainingAmount) {
        this.remainingAmount = remainingAmount != null ? remainingAmount : BigDecimal.ZERO;
    }

    // ==========================================
    // Métodos de conveniencia (NO tocar)
    // ==========================================
    public void addLineItem(LineItem item) {
        if (lineItems == null) {
            lineItems = new ArrayList<>();
        }
        lineItems.add(item);
        item.setInvoice(this);
    }

    public void removeLineItem(LineItem item) {
        lineItems.remove(item);
        item.setInvoice(null);
    }

    public void addPayment(Payment payment) {
        if (payments == null) {
            payments = new ArrayList<>();
        }
        payments.add(payment);
        payment.setInvoice(this);
    }

    // ==========================================
    // ❌ CAMBIO 6: ELIMINAR o marcar como @Deprecated
    // ==========================================
    /**
     * @deprecated Usar PaymentService.createPayment() en su lugar
     * Este método NO actualiza correctamente los montos desde la BD
     */
    @Deprecated
    public void markAsPaid(BigDecimal amount) {
        throw new UnsupportedOperationException(
                "Use PaymentService.createPayment() instead. This method is deprecated."
        );
    }

    // ==========================================
    // Validaciones (NO tocar)
    // ==========================================
    public boolean isOverdue() {
        return status != InvoiceStatus.PAID
                && status != InvoiceStatus.CANCELLED
                && dueDate != null
                && dueDate.isBefore(LocalDate.now());
    }

    public boolean isFullyPaid() {
        return status == InvoiceStatus.PAID
                || (remainingAmount != null && remainingAmount.compareTo(BigDecimal.ZERO) <= 0);
    }
}