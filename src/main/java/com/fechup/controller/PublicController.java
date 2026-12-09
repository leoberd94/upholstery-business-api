package com.fechup.controller;

import com.fechup.Request.RejectRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.modelos.Invoice;
import com.fechup.response.EstimateResponse;
import com.fechup.response.InvoiceResponse;
import com.fechup.service.EmailService; // ✅ AGREGAR
import com.fechup.service.EstimateService;
import com.fechup.service.InvoiceService;
import com.fechup.service.PdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class PublicController {

    private final EstimateService estimateService;
    private final InvoiceService invoiceService;
    private final EmailService emailService; // ✅ AGREGAR

    @Autowired
    private PdfService pdfService;
    @Autowired
    private InvoiceRepository invoiceRepository;

    @GetMapping("/estimates/view/{token}")
    public ResponseEntity<EstimateResponse> viewEstimate(
            @PathVariable String token,
            @RequestHeader(value = "User-Agent", required = false) String userAgent,
            @RequestHeader(value = "X-Forwarded-For", required = false) String ipAddress) {

        // ✅ Registrar en EmailTracking
        emailService.trackEmailOpen(token, userAgent, ipAddress);

        EstimateResponse estimate = estimateService.getEstimateByToken(token);
        estimateService.markAsViewed(token);
        return ResponseEntity.ok(estimate);
    }

    @PostMapping("/estimates/accept/{token}")
    public ResponseEntity<EstimateResponse> acceptEstimate(@PathVariable String token) {
        return ResponseEntity.ok(estimateService.acceptEstimate(token));
    }

    @PostMapping("/estimates/reject/{token}")
    public ResponseEntity<EstimateResponse> rejectEstimate(
            @PathVariable String token,
            @RequestBody RejectRequest request) {
        return ResponseEntity.ok(estimateService.rejectEstimate(token, request.getReason()));
    }

    @PostMapping("/estimates/convert-to-invoice/{token}")
    public ResponseEntity<InvoiceResponse> convertEstimateToInvoicePublic(@PathVariable String token) {
        return ResponseEntity.ok(estimateService.convertToInvoiceByToken(token)); // ✅ Usar el método renombrado
    }

    @GetMapping("/invoices/view/{token}")
    public ResponseEntity<InvoiceResponse> viewInvoice(
            @PathVariable String token,
            @RequestHeader(value = "User-Agent", required = false) String userAgent,
            @RequestHeader(value = "X-Forwarded-For", required = false) String ipAddress) {

        // ✅ Registrar en EmailTracking
        emailService.trackEmailOpen(token, userAgent, ipAddress);

        InvoiceResponse invoice = invoiceService.getInvoiceByToken(token);
        invoiceService.markAsViewed(token);
        return ResponseEntity.ok(invoice);
    }

    @GetMapping("/invoices/{token}/download")
    public ResponseEntity<byte[]> downloadInvoicePdfByToken(@PathVariable String token) {
        try {
            // Obtener invoice por token
            Invoice invoice = invoiceRepository.findByTrackingToken(token)
                    .orElseThrow(() -> new RuntimeException("Invoice not found"));

            // Generar PDF
            byte[] pdfBytes = pdfService.generateInvoicePdf(invoice);

            // Preparar headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment",
                    "Invoice_" + invoice.getInvoiceNumber() + ".pdf");
            headers.setContentLength(pdfBytes.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(pdfBytes);

        } catch (Exception e) {
            log.error("Error generando PDF: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}