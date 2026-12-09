package com.fechup.Request;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO para crear o actualizar una factura
 *
 * Puede crearse de dos formas:
 * 1. Desde un estimado aceptado: solo enviar estimateId y las fechas
 * 2. Desde cero: enviar lineItems completos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceRequest {

    /**
     * ID del cliente (obligatorio)
     */
    @NotNull(message = "Customer ID is required")
    private Long customerId;

    /**
     * ID del estimado (opcional)
     * Si se envía, se copiarán automáticamente los lineItems del estimado
     */
    private Long estimateId;

    /**
     * Fecha de emisión de la factura (obligatorio)
     */
    @NotNull(message = "Issue date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate issueDate;

    /**
     * Fecha de vencimiento (obligatorio)
     */
    @NotNull(message = "Due date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    /**
     * Items de la factura (productos/servicios)
     * Solo requerido si NO se está creando desde un estimado
     */
    @Valid
    private List<LineItemRequest> lineItems;

    /**
     * Notas adicionales para el cliente
     */
    private String notes;

    /**
     * Términos y condiciones
     */
    private String terms;
}

