package com.fechup.controller;

import com.fechup.Request.EstimateRequest;
import com.fechup.Request.RejectRequest;
import com.fechup.Request.SendEmailRequest;
import com.fechup.interfaces.EstimateRepository;
import com.fechup.modelos.Estimate;
import com.fechup.modelos.EstimateStatus;
import com.fechup.response.EmailTrackingResponse;
import com.fechup.response.EstimateResponse;
import com.fechup.response.InvoiceResponse;
import com.fechup.service.EmailService;
import com.fechup.service.EstimateService;
import com.fechup.service.PdfService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/estimates")
@RequiredArgsConstructor
public class EstimateController {

    private final EstimateService estimateService;
    private final EmailService emailService;

    @Autowired
    private PdfService pdfService;

    @Autowired
    private EstimateRepository estimateRepository;

    @PostMapping
    public ResponseEntity<EstimateResponse> create(@Valid @RequestBody EstimateRequest request) {
        EstimateResponse response = estimateService.createEstimate(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EstimateResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EstimateRequest request) {
        EstimateResponse response = estimateService.updateEstimate(id, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EstimateResponse> getById(@PathVariable Long id) {
        EstimateResponse response = estimateService.getEstimate(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/number/{estimateNumber}")
    public ResponseEntity<EstimateResponse> getByNumber(@PathVariable String estimateNumber) {
        EstimateResponse response = estimateService.getEstimateByNumber(estimateNumber);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<EstimateResponse>> getAll() {
        List<EstimateResponse> response = estimateService.getAllEstimates();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<EstimateResponse>> getByCustomer(@PathVariable Long customerId) {
        List<EstimateResponse> response = estimateService.getEstimatesByCustomer(customerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<EstimateResponse>> getByStatus(@PathVariable EstimateStatus status) {
        List<EstimateResponse> response = estimateService.getEstimatesByStatus(status);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/send")
    public ResponseEntity<EmailTrackingResponse> send(
            @PathVariable Long id,
            @Valid @RequestBody SendEmailRequest request) {
        EmailTrackingResponse response = emailService.sendEstimate(id, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<EstimateResponse> accept(@PathVariable Long id) {
        EstimateResponse estimate = estimateService.getEstimate(id);
        EstimateResponse response = estimateService.acceptEstimate(estimate.getTrackingToken());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<EstimateResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectRequest request) {
        EstimateResponse estimate = estimateService.getEstimate(id);
        EstimateResponse response = estimateService.rejectEstimate(
                estimate.getTrackingToken(), request.getReason());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        estimateService.deleteEstimate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/duplicate")
    public ResponseEntity<EstimateResponse> duplicate(@PathVariable Long id) {
        EstimateResponse response = estimateService.duplicateEstimate(id);
        return ResponseEntity.ok(response);
    }

    // ==========================================
    // ENDPOINTS ADMIN: Conversión a Invoice
    // ==========================================

    /**
     * Convertir estimate a invoice (ADMIN - requiere autenticación)
     * POST /api/estimates/{id}/convert-to-invoice
     */
    @PostMapping("/{id}/convert-to-invoice")
    public ResponseEntity<?> convertToInvoice(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> request) {

        try {
            LocalDate dueDate = null;
            if (request != null && request.containsKey("dueDate")) {
                dueDate = LocalDate.parse(request.get("dueDate"));
            }

            InvoiceResponse invoice = estimateService.convertToInvoice(id, dueDate);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "success", true,
                    "message", "Estimate converted to invoice successfully",
                    "invoice", invoice));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()));
        }
    }

    /**
     * Descargar presupuesto como PDF (Admin)
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadEstimatePdf(@PathVariable Long id) {
        try {
            Estimate estimate = estimateRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Estimate not found"));

            byte[] pdfBytes = pdfService.generateEstimatePdf(estimate);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "Estimate_" + estimate.getEstimateNumber() + ".pdf");
            headers.setContentLength(pdfBytes.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(pdfBytes);
        } catch (Exception e) {
            log.error("Error generating Estimate Admin PDF: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Verificar si estimate ya fue convertido
     * GET /api/estimates/{id}/is-converted
     */
    @GetMapping("/{id}/is-converted")
    public ResponseEntity<?> isConverted(@PathVariable Long id) {
        boolean isConverted = estimateService.isEstimateConverted(id);

        return ResponseEntity.ok(Map.of(
                "estimateId", id,
                "isConverted", isConverted));
    }

    /**
     * Obtener invoice creado desde estimate
     * GET /api/estimates/{id}/invoice
     */
    @GetMapping("/{id}/invoice")
    public ResponseEntity<?> getInvoiceFromEstimate(@PathVariable Long id) {
        try {
            InvoiceResponse invoice = estimateService.getInvoiceFromEstimate(id);
            return ResponseEntity.ok(invoice);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", e.getMessage()));
        }
    }
}