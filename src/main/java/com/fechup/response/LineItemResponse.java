package com.fechup.response;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO Response para LineItem (producto o servicio)
 * Contiene todos los datos incluyendo cálculos automáticos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LineItemResponse {
    /**
     * ID único del LineItem
     */
    private Long id;

    /**
     * Descripción del producto o servicio
     */
    private String description;

    /**
     * Cantidad de unidades
     */
    private Integer quantity;

    /**
     * Precio por unidad
     */
    private BigDecimal unitPrice;

    /**
     * Descuento aplicado (monto fijo)
     */
    private BigDecimal discount;

    /**
     * Tasa de impuesto (porcentaje)
     */
    private BigDecimal taxRate;

    /**
     * Subtotal calculado: (quantity * unitPrice) - discount
     * Este valor se calcula automáticamente
     */
    private BigDecimal subtotal;

    /**
     * Total calculado: subtotal + (subtotal * taxRate / 100)
     * Este valor se calcula automáticamente e incluye impuestos
     */
    private BigDecimal total;

    /**
     * Orden del item en la lista
     */
    private Integer itemOrder;

    // ==================== CAMPOS ADICIONALES OPCIONALES ====================

    /**
     * Monto de impuesto calculado
     * Útil para mostrar desglose al cliente
     */
    private BigDecimal taxAmount;

    /**
     * Porcentaje de descuento (si se quiere mostrar)
     * Calculado como: (discount / (quantity * unitPrice)) * 100
     */
    private BigDecimal discountPercentage;
}
