package com.fechup.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "line_items")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal unitPrice;

    @Column(precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal discount = BigDecimal.ZERO;  // Porcentaje: 5 = 5%

    @Column(precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal taxRate = BigDecimal.ZERO;   // Porcentaje: 7 = 7%

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Integer itemOrder = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estimate_id")
    private Estimate estimate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    /**
     * ✅ CORREGIDO - Calcula los totales antes de guardar o actualizar
     */
    @PrePersist
    @PreUpdate
    protected void calculateTotals() {
        // Asegurar que los valores no sean null
        if (quantity == null) quantity = 0;
        if (unitPrice == null) unitPrice = BigDecimal.ZERO;
        if (discount == null) discount = BigDecimal.ZERO;
        if (taxRate == null) taxRate = BigDecimal.ZERO;

        // ✅ Paso 1: Calcular el monto base (precio * cantidad)
        BigDecimal baseAmount = BigDecimal.valueOf(quantity)
                .multiply(unitPrice)
                .setScale(2, RoundingMode.HALF_UP);

        // ✅ Paso 2: Aplicar descuento si existe (discount es un PORCENTAJE)
        BigDecimal discountAmount = BigDecimal.ZERO;
        if (discount.compareTo(BigDecimal.ZERO) > 0) {
            discountAmount = baseAmount
                    .multiply(discount)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        }

        // ✅ Paso 3: Subtotal = Base - Descuento
        subtotal = baseAmount.subtract(discountAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // Asegurar que el subtotal no sea negativo
        if (subtotal.compareTo(BigDecimal.ZERO) < 0) {
            subtotal = BigDecimal.ZERO;
        }

        // ✅ Paso 4: Calcular impuesto sobre el subtotal (taxRate es un PORCENTAJE)
        BigDecimal taxAmount = BigDecimal.ZERO;
        if (taxRate.compareTo(BigDecimal.ZERO) > 0) {
            taxAmount = subtotal
                    .multiply(taxRate)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        }

        // ✅ Paso 5: Total = Subtotal + Impuesto
        total = subtotal.add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * ✅ Método helper para obtener el subtotal calculado
     */
    public BigDecimal getSubtotal() {
        // Si aún no se ha calculado, calcularlo
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) == 0) {
            calculateTotals();
        }
        return subtotal;
    }

    /**
     * ✅ Método helper para obtener el total calculado
     */
    public BigDecimal getTotal() {
        // Si aún no se ha calculado, calcularlo
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            calculateTotals();
        }
        return total;
    }

    /**
     * ✅ Método helper para obtener el monto del descuento aplicado
     */
    public BigDecimal getDiscountAmount() {
        if (quantity == null || unitPrice == null || discount == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal baseAmount = BigDecimal.valueOf(quantity)
                .multiply(unitPrice);

        return baseAmount
                .multiply(discount)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    /**
     * ✅ Método helper para obtener el monto del impuesto aplicado
     */
    public BigDecimal getTaxAmount() {
        BigDecimal currentSubtotal = getSubtotal();

        if (taxRate == null || taxRate.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return currentSubtotal
                .multiply(taxRate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }
}