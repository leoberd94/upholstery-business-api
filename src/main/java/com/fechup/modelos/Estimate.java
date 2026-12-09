package com.fechup.modelos;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "estimates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Estimate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String estimateNumber;

    @Column(nullable = false, unique = true)
    private String trackingToken;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default // ✅ SOLUCIÓN
    private EstimateStatus status = EstimateStatus.DRAFT;

    @Column(nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false)
    private LocalDate expiryDate;

    @OneToMany(mappedBy = "estimate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemOrder ASC")
    @Builder.Default // ✅ CRÍTICO: Esto fuerza la inicialización
    private List<LineItem> lineItems = new ArrayList<>();

    @Column(precision = 19, scale = 2)
    @Builder.Default // ✅ SOLUCIÓN
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default // ✅ SOLUCIÓN
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default // ✅ SOLUCIÓN
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default // ✅ SOLUCIÓN
    private BigDecimal total = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal subtotalBeforeFee = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(columnDefinition = "TEXT")
    private String terms;

    // Email tracking
    private LocalDateTime sentAt;
    private LocalDateTime viewedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime rejectedAt;

    private String rejectionReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (trackingToken == null) {
            trackingToken = UUID.randomUUID().toString();
        }
        if (lineItems == null) { // ✅ Validación de seguridad extra
            lineItems = new ArrayList<>();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void calculateTotals() {
        // ✅ Validación adicional
        if (lineItems == null) {
            lineItems = new ArrayList<>();
        }

        subtotal = lineItems.stream()
                .map(LineItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        taxAmount = lineItems.stream()
                .map(item -> item.getTotal().subtract(item.getSubtotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        discountAmount = lineItems.stream()
                .map(LineItem::getDiscount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        total = lineItems.stream()
                .map(LineItem::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void addLineItem(LineItem item) {
        // ✅ Validación de seguridad
        if (lineItems == null) {
            lineItems = new ArrayList<>();
        }
        lineItems.add(item);
        item.setEstimate(this);
    }

    public void removeLineItem(LineItem item) {
        // ✅ Validación de seguridad
        if (lineItems != null) {
            lineItems.remove(item);
            item.setEstimate(null);
        }
    }
}