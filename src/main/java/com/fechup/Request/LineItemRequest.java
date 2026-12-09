package com.fechup.Request;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineItemRequest {
    /**
     * Descripción del producto o servicio
     * Ejemplo: "Desarrollo de sitio web", "Consultoría por hora"
     */
    @NotBlank(message = "Description is required")
    @Size(min = 3, max = 500, message = "Description must be between 3 and 500 characters")
    private String description;

    /**
     * Cantidad de unidades
     * Ejemplo: 10 horas, 5 productos, 1 servicio
     */
    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 999999, message = "Quantity cannot exceed 999999")
    private Integer quantity;

    /**
     * Precio por unidad
     * Ejemplo: $150.00 por hora, $50.00 por producto
     */
    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.01", message = "Unit price must be greater than 0")
    @DecimalMax(value = "9999999.99", message = "Unit price is too large")
    @Digits(integer = 7, fraction = 2, message = "Unit price must have at most 2 decimal places")
    private BigDecimal unitPrice;

    /**
     * Descuento aplicado (monto fijo, no porcentaje)
     * Ejemplo: $100.00 de descuento
     * Por defecto: 0
     */
    @DecimalMin(value = "0.0", message = "Discount cannot be negative")
    @DecimalMax(value = "9999999.99", message = "Discount is too large")
    @Digits(integer = 7, fraction = 2, message = "Discount must have at most 2 decimal places")
    private BigDecimal discount;

    /**
     * Tasa de impuesto (porcentaje)
     * Ejemplo: 10.0 para 10%, 16.0 para 16%
     * Por defecto: 0
     */
    @DecimalMin(value = "0.0", message = "Tax rate cannot be negative")
    @DecimalMax(value = "100.0", message = "Tax rate cannot exceed 100%")
    @Digits(integer = 3, fraction = 2, message = "Tax rate must have at most 2 decimal places")
    private BigDecimal taxRate;

    /**
     * Orden del item en la lista (para ordenar visualmente)
     * Ejemplo: 0, 1, 2, 3...
     * Por defecto: 0
     */
    @Min(value = 0, message = "Item order cannot be negative")
    private Integer itemOrder;

}
