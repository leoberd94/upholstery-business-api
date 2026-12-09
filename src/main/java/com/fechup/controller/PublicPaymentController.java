package com.fechup.controller;

import com.fechup.Request.SquarePaymentRequest;
import com.fechup.response.InvoiceResponse;
import com.fechup.response.PaymentResponse;
import com.fechup.service.PublicPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/public/invoices")
@RequiredArgsConstructor
public class PublicPaymentController {
    private final PublicPaymentService publicPaymentService;
    private final com.fechup.service.SquarePaymentService squarePaymentService;

    @GetMapping("/{token}/pay")
    public ResponseEntity<?> getInvoiceForPayment(@PathVariable String token) {
        try {
            InvoiceResponse invoice = publicPaymentService.getInvoiceByToken(token);

            if (invoice.getRemainingAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Esta factura ya está pagada",
                        "status", "PAID"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("invoice", invoice);
            response.put("canPay", true);
            response.put("token", token);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Enlace inválido o expirado",
                    "message", e.getMessage()));
        }
    }

    // ✅ PAGO COMPLETO (100% del saldo)
    @PostMapping("/{token}/checkout")
    public ResponseEntity<?> createPublicCheckout(@PathVariable String token) {
        try {
            String checkoutUrl = publicPaymentService.createPublicCheckoutLink(token);
            return ResponseEntity.ok(Map.of(
                    "checkoutUrl", checkoutUrl,
                    "message", "Link creado exitosamente"));
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "No se pudo crear el link",
                    "message", e.getMessage()));
        }
    }

    // ✅ PAGO PERSONALIZADO (mínimo 30%)
    @PostMapping("/{token}/checkout/custom")
    public ResponseEntity<?> createCustomCheckout(
            @PathVariable String token,
            @RequestBody Map<String, BigDecimal> request) {
        try {
            BigDecimal customAmount = request.get("amount");
            String checkoutUrl = publicPaymentService.createPublicCheckoutLink(token, customAmount);
            return ResponseEntity.ok(Map.of(
                    "checkoutUrl", checkoutUrl,
                    "message", "Link creado exitosamente",
                    "amount", customAmount));
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage()));
        }
    }

    @PostMapping("/{token}/pay")
    public ResponseEntity<?> processPublicPayment(
            @PathVariable String token,
            @RequestBody SquarePaymentRequest request) {
        try {
            PaymentResponse payment = publicPaymentService.processPublicPayment(token, request);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "payment", payment,
                    "message", "Pago exitoso"));
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "Error procesando el pago",
                    "message", e.getMessage()));
        }
    }

    @GetMapping("/success")
    public ResponseEntity<?> paymentSuccess(
            @RequestParam String token,
            @RequestParam(required = false) String transactionId) {
        try {
            Map<String, Object> response = publicPaymentService.handlePaymentSuccess(token, transactionId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Pago procesado"));
        }
    }

    @GetMapping("/cancel")
    public ResponseEntity<?> paymentCancel(@RequestParam String token) {
        return ResponseEntity.ok(Map.of(
                "status", "cancelled",
                "message", "Pago cancelado"));
    }

    @GetMapping("/debug/square-test")
    public ResponseEntity<?> testSquare() {
        return ResponseEntity.ok(squarePaymentService.testConnection());
    }
}