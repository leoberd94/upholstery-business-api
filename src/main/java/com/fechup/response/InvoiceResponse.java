package com.fechup.response;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO de respuesta para Invoice
 * Contiene toda la información de una factura para enviar al cliente
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvoiceResponse {

    // ==================== IDENTIFICACIÓN ====================

    /**
     * ID único de la factura
     */
    private Long id;

    /**
     * Número de factura (ej: INV-2024-0001)
     */
    private String invoiceNumber;



    private String trackingToken;
    // ==================== CLIENTE ====================

    /**
     * Información del cliente
     */
    private CustomerResponse customer;

    // ==================== ESTIMADO ORIGEN ====================

    /**
     * ID del estimado desde el cual se creó (si aplica)
     */
    private Long sourceEstimateId;

    /**
     * Número del estimado origen (ej: EST-2024-0001)
     */
    private String sourceEstimateNumber;




    // ==================== ESTADO Y FECHAS ====================

    /**
     * Estado actual de la factura
     * Valores: DRAFT, SENT, VIEWED, PARTIALLY_PAID, PAID, OVERDUE, CANCELLED
     */
    private String status;

    /**
     * Fecha de emisión de la factura
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate issueDate;

    /**
     * Fecha de vencimiento
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    // ==================== ITEMS Y TOTALES ====================

    /**
     * Lista de productos/servicios en la factura
     */
    private List<LineItemResponse> lineItems;

    /**
     * Subtotal (sin impuestos ni descuentos)
     */
    private BigDecimal subtotal;

    /**
     * Total de impuestos
     */
    private BigDecimal taxAmount;

    /**
     * Total de descuentos aplicados
     */
    private BigDecimal discountAmount;

    /**
     * Total final de la factura
     */
    private BigDecimal total;

    /**
     * Monto ya pagado
     */
    private BigDecimal paidAmount;

    /**
     * Monto pendiente por pagar
     */
    private BigDecimal remainingAmount;

    // ==================== NOTAS Y TÉRMINOS ====================

    /**
     * Notas adicionales para el cliente
     */
    private String notes;

    /**
     * Términos y condiciones
     */
    private String terms;

    // ==================== EMAIL TRACKING ====================

    /**
     * Cuándo se envió el correo
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime sentAt;

    /**
     * Cuándo el cliente vio la factura
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime viewedAt;

    /**
     * Cuándo se pagó completamente
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime paidAt;

    // ==================== AUDITORÍA ====================

    /**
     * Fecha de creación
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * Última actualización
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    // ==================== CAMPOS CALCULADOS ====================

    /**
     * Indica si la factura está vencida
     */
    private Boolean isOverdue;

    /**
     * Indica si está completamente pagada
     */
    private Boolean isFullyPaid;

    /**
     * Días hasta que venza (número positivo)
     */
    private Integer daysUntilDue;

    /**
     * Días de retraso (número positivo si está vencida)
     */
    private Integer daysOverdue;

    /**
     * URL pública para que el cliente vea la factura sin login
     */
    private String publicViewUrl;
}
