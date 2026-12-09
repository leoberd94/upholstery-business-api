package com.fechup.controller;
import com.fechup.Request.PaymentRequest;
import com.fechup.Request.SquareCheckoutRequest;
import com.fechup.Request.SquarePaymentRequest;
import com.fechup.response.InvoicePaymentResponse;
import com.fechup.response.PaymentResponse;
import com.fechup.service.PaymentService;
import com.fechup.service.SquarePaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;
    private final SquarePaymentService squarePaymentService;

    /**
     * Registrar un pago manualmente (admin)
     * POST /api/payments
     */
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Procesar pago con Square (desde frontend)
     * POST /api/payments/square
     */
    @PostMapping("/square")
    public ResponseEntity<PaymentResponse> processSquarePayment(
            @Valid @RequestBody SquarePaymentRequest request) {
        PaymentResponse response = squarePaymentService.processPayment(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Crear checkout link de Square
     * POST /api/payments/square/checkout
     */
    @PostMapping("/square/checkout")
    public ResponseEntity<Map<String, String>> createCheckoutLink(
            @Valid @RequestBody SquareCheckoutRequest request) {
        String checkoutUrl = squarePaymentService.createCheckoutLink(request);
        return ResponseEntity.ok(Map.of(
                "checkoutUrl", checkoutUrl,
                "message", "Checkout link created successfully"
        ));
    }

    /**
     * Obtener un pago por ID
     * GET /api/payments/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long id) {
        PaymentResponse response = (PaymentResponse) paymentService.getPaymentById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener todos los pagos de una invoice
     * GET /api/payments/invoice/{invoiceId}
     */
    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByInvoice(
            @PathVariable Long invoiceId) {
        List<PaymentResponse> payments = paymentService.getPaymentsByInvoice(invoiceId);
        return ResponseEntity.ok(payments);
    }

    /**
     * Obtener resumen completo de pagos de una invoice
     * GET /api/payments/invoice/{invoiceId}/summary
     */
    @GetMapping("/invoice/{invoiceId}/summary")
    public ResponseEntity<InvoicePaymentResponse> getInvoicePaymentSummary(
            @PathVariable Long invoiceId) {
        InvoicePaymentResponse summary = paymentService.getInvoicePaymentSummary(invoiceId);
        return ResponseEntity.ok(summary);
    }

    /**
     * Procesar reembolso
     * POST /api/payments/{id}/refund
     */
    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponse> refundPayment(
            @PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {

        BigDecimal amount = new BigDecimal(requestBody.get("amount").toString());
        String reason = requestBody.getOrDefault("reason", "Refund requested").toString();

        PaymentResponse response = squarePaymentService.refundPayment(id, amount, reason);
        return ResponseEntity.ok(response);
    }

    /**
     * Marcar un pago como fallido
     * PATCH /api/payments/{id}/fail
     */
    @PatchMapping("/{id}/fail")
    public ResponseEntity<PaymentResponse> markAsFailed(
            @PathVariable Long id,
            @RequestBody Map<String, String> requestBody) {

        String reason = requestBody.getOrDefault("reason", "Payment failed");
        PaymentResponse response = paymentService.markPaymentAsFailed(id, reason);
        return ResponseEntity.ok(response);
    }

    /**
     * Verificar estado de un pago en Square
     * GET /api/payments/square/status/{transactionId}
     */
    @GetMapping("/square/status/{transactionId}")
    public ResponseEntity<Map<String, String>> getSquarePaymentStatus(
            @PathVariable String transactionId) {
        String status = squarePaymentService.getPaymentStatus(transactionId);
        return ResponseEntity.ok(Map.of(
                "transactionId", transactionId,
                "status", status
        ));
    }
}
