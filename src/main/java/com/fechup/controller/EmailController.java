package com.fechup.controller;


import com.fechup.Request.SendEmailRequest;
import com.fechup.modelos.DocumentTypeEnum;
import com.fechup.response.EmailTrackingResponse;
import com.fechup.service.EmailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;

    /**
     * Enviar estimate por email
     * POST /api/email/estimate/{id}/send
     */
    @PostMapping("/estimate/{id}/send")
    public ResponseEntity<EmailTrackingResponse> sendEstimate(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) SendEmailRequest request) {

        if (request == null) {
            request = new SendEmailRequest();
        }

        EmailTrackingResponse response = emailService.sendEstimate(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Enviar invoice por email
     * POST /api/email/invoice/{id}/send
     */
    @PostMapping("/invoice/{id}/send")
    public ResponseEntity<EmailTrackingResponse> sendInvoice(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) SendEmailRequest request) {

        if (request == null) {
            request = new SendEmailRequest();
        }

        EmailTrackingResponse response = emailService.sendInvoice(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener estadísticas de tracking
     */
    @GetMapping("/tracking/estimate/{id}/stats")
    public ResponseEntity<Map<String, Object>> getEstimateTrackingStats(@PathVariable Long id) {
        Map<String, Object> stats = emailService.getDocumentTrackingStats(
                DocumentTypeEnum.ESTIMATE, id);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/tracking/invoice/{id}/stats")
    public ResponseEntity<Map<String, Object>> getInvoiceTrackingStats(@PathVariable Long id) {
        Map<String, Object> stats = emailService.getDocumentTrackingStats(
                DocumentTypeEnum.INVOICE, id);
        return ResponseEntity.ok(stats);
    }
}
