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
 * DTO Response con toda la información de un Estimate (Cotización/Presupuesto)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EstimateResponse {
    // ==================== IDENTIFICACIÓN ====================

    /**
     * ID único del estimado
     */
    private Long id;

    /**
     * Número de estimado generado automáticamente
     * Ejemplo: "EST-2024-0001"
     */
    private String estimateNumber;

    // ==================== CLIENTE ====================

    /**
     * Información completa del cliente
     */
    private CustomerResponse customer;

    // ==================== ESTADO Y FECHAS ====================

    /**
     * Estado actual del estimado
     * Valores posibles: DRAFT, SENT, VIEWED, ACCEPTED, REJECTED, EXPIRED, CONVERTED
     */
    private String status;

    /**
     * Fecha de emisión del estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate issueDate;

    /**
     * Fecha de expiración
     * Después de esta fecha el estimado se marca como EXPIRED
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    // ==================== ITEMS Y TOTALES ====================

    /**
     * Lista de productos/servicios incluidos en el estimado
     */
    private List<LineItemResponse> lineItems;

    /**
     * Subtotal (suma de todos los items sin impuestos)
     */
    private BigDecimal subtotal;

    /**
     * Total de impuestos aplicados
     */
    private BigDecimal taxAmount;

    /**
     * Total de descuentos aplicados
     */
    private BigDecimal discountAmount;

    /**
     * Total final del estimado (incluye impuestos, descuentos)
     */
    private BigDecimal total;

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
     * Fecha y hora en que se envió el correo al cliente
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime sentAt;

    /**
     * Fecha y hora en que el cliente vio/abrió el estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime viewedAt;

    /**
     * Fecha y hora en que el cliente aceptó el estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime acceptedAt;

    /**
     * Fecha y hora en que el cliente rechazó el estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime rejectedAt;

    /**
     * Razón por la cual el cliente rechazó el estimado
     */
    private String rejectionReason;

    // ==================== AUDITORÍA ====================

    /**
     * Fecha de creación del estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * Última actualización del estimado
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    // ==================== CAMPOS CALCULADOS ====================

    /**
     * Indica si el estimado está expirado
     * true = la fecha de expiración ya pasó
     */
    private Boolean isExpired;

    /**
     * Indica si el estimado fue convertido a factura
     */
    private Boolean isConverted;

    /**
     * Días restantes hasta la expiración (número positivo)
     * null si ya expiró
     */
    private Integer daysUntilExpiry;

    /**
     * Días transcurridos desde la expiración (número positivo)
     * null si aún no expira
     */
    private Integer daysExpired;

    /**
     * ID de la factura creada desde este estimado (si aplica)
     */
    private Long convertedInvoiceId;

    /**
     * Número de la factura creada desde este estimado (si aplica)
     * Ejemplo: "INV-2024-0001"
     */
    private String convertedInvoiceNumber;

    /**
     * URL pública para que el cliente vea el estimado sin login
     * Ejemplo: "https://tuapp.com/public/estimates/view/{token}"
     */
    private String publicViewUrl;

    /**
     * URL pública para que el cliente acepte el estimado
     * Ejemplo: "https://tuapp.com/public/estimates/accept/{token}"
     */
    private String publicAcceptUrl;

    /**
     * URL pública para que el cliente rechace el estimado
     * Ejemplo: "https://tuapp.com/public/estimates/reject/{token}"
     */
    private String publicRejectUrl;

    /**
     * Token único de rastreo para acciones públicas
     */
    private String trackingToken;

}
