package com.fechup.controller;

import com.fechup.Request.InvoiceRequest;
import com.fechup.Request.SendEmailRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.modelos.Invoice;
import com.fechup.modelos.InvoiceStatus;
import com.fechup.response.EmailTrackingResponse;
import com.fechup.response.InvoiceResponse;
import com.fechup.service.EmailService;
import com.fechup.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import com.fechup.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Slf4j
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {
    private final InvoiceService invoiceService;
    private final EmailService emailService;
    @Autowired
    private PdfService pdfService;
    @Autowired
    private InvoiceRepository invoiceRepository;

    /**
     * Crear una nueva factura (desde cero o desde estimado)
     */
    @PostMapping
    public ResponseEntity<InvoiceResponse> createInvoice(@Valid @RequestBody InvoiceRequest request) {
        InvoiceResponse response = invoiceService.createInvoice(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Actualizar una factura existente (solo DRAFT)
     */
    @PutMapping("/{id}")
    public ResponseEntity<InvoiceResponse> updateInvoice(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceRequest request) {
        InvoiceResponse response = invoiceService.updateInvoice(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener una factura por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoiceById(@PathVariable Long id) {
        InvoiceResponse response = invoiceService.getInvoice(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener una factura por número
     */
    @GetMapping("/number/{invoiceNumber}")
    public ResponseEntity<InvoiceResponse> getInvoiceByNumber(@PathVariable String invoiceNumber) {
        InvoiceResponse response = invoiceService.getInvoiceByNumber(invoiceNumber);
        return ResponseEntity.ok(response);
    }

    /**
     * Listar todas las facturas
     */
    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices() {
        List<InvoiceResponse> response = invoiceService.getAllInvoices();
        return ResponseEntity.ok(response);
    }

    /**
     * Listar facturas por cliente
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<InvoiceResponse>> getInvoicesByCustomer(@PathVariable Long customerId) {
        List<InvoiceResponse> response = invoiceService.getInvoicesByCustomer(customerId);
        return ResponseEntity.ok(response);
    }

    /**
     * Listar facturas por estado
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<InvoiceResponse>> getInvoicesByStatus(@PathVariable InvoiceStatus status) {
        List<InvoiceResponse> response = invoiceService.getInvoicesByStatus(status);
        return ResponseEntity.ok(response);
    }

    /**
     * Enviar factura por correo
     */
    @PostMapping("/{id}/send")
    public ResponseEntity<EmailTrackingResponse> sendInvoice(
            @PathVariable Long id,
            @Valid @RequestBody SendEmailRequest request) {
        EmailTrackingResponse response = emailService.sendInvoice(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Registrar un pago
     */
    @PostMapping("/{id}/payment")
    public ResponseEntity<InvoiceResponse> recordPayment(
            @PathVariable Long id,
            @RequestParam BigDecimal amount) {
        InvoiceResponse response = invoiceService.recordPayment(id, amount);
        return ResponseEntity.ok(response);
    }

    /**
     * Cancelar factura
     */
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<InvoiceResponse> cancelInvoice(@PathVariable Long id) {
        InvoiceResponse response = invoiceService.cancelInvoice(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Eliminar factura (solo DRAFT)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInvoice(@PathVariable Long id) {
        invoiceService.deleteInvoice(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Duplicar factura
     */
    @PostMapping("/{id}/duplicate")
    public ResponseEntity<InvoiceResponse> duplicateInvoice(@PathVariable Long id) {
        InvoiceResponse response = invoiceService.duplicateInvoice(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Descargar factura como PDF (Admin)
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        try {
            Invoice invoice = invoiceRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Invoice not found"));

            byte[] pdfBytes = pdfService.generateInvoicePdf(invoice);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "Invoice_" + invoice.getInvoiceNumber() + ".pdf");
            headers.setContentLength(pdfBytes.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(pdfBytes);
        } catch (Exception e) {
            log.error("Error generating Admin PDF: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    /**
     * Descargar invoice como PDF usando tracking token (público - no requiere auth)
     * GET /api/public/invoice/{token}/download
     */

}
