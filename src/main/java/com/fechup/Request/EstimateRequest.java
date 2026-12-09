package com.fechup.Request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO Request para crear o actualizar un Estimate (Cotización/Presupuesto)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimateRequest {
    /**
     * ID del cliente al que se le envía el estimado (opcional si se envía
     * newCustomer)
     */
    private Long customerId;

    /**
     * Datos para crear un nuevo cliente automáticamente (opcional)
     */
    private CustomerRequest newCustomer;

    /**
     * Fecha de emisión del estimado (obligatorio)
     * Formato: yyyy-MM-dd
     * Ejemplo: "2024-12-30"
     */
    @NotNull(message = "Issue date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate issueDate;

    /**
     * Fecha de expiración del estimado (obligatorio)
     * Debe ser una fecha futura
     * Después de esta fecha, el estimado se marca como EXPIRED automáticamente
     * Formato: yyyy-MM-dd
     * Ejemplo: "2025-01-30"
     */
    @NotNull(message = "Expiry date is required")
    @Future(message = "Expiry date must be in the future")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    /**
     * Lista de productos/servicios incluidos en el estimado (obligatorio)
     * Debe tener al menos 1 item
     */
    @NotEmpty(message = "At least one line item is required")
    @Valid
    private List<LineItemRequest> lineItems;

    /**
     * Notas adicionales para el cliente (opcional)
     * Ejemplo: "Gracias por su preferencia", "Precios válidos por 30 días"
     */
    private String notes;

    /**
     * Términos y condiciones (opcional)
     * Ejemplo: "50% adelanto, 50% contra entrega", "Garantía de 1 año"
     */
    private String terms;
}
