package com.fechup.controller;
import com.fechup.Request.PaymentRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.PaymentRepository;
import com.fechup.modelos.Invoice;
import com.fechup.modelos.PaymentMethod;
import com.fechup.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api/webhooks/square")
@RequiredArgsConstructor
public class SquareWebhookController {
    private final PaymentService paymentService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @PostMapping
    public ResponseEntity<?> handleSquareWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Square-Signature", required = false) String signature) {

        try {
            log.info("🔔 Webhook recibido de Square");

            JSONObject json = new JSONObject(payload);
            String eventType = json.getString("type");

            log.info("📋 Tipo de evento: {}", eventType);

            if ("payment.updated".equals(eventType)) {
                JSONObject eventData = json.getJSONObject("data").getJSONObject("object");
                JSONObject payment = eventData.getJSONObject("payment");

                String paymentId = payment.getString("id");
                String status = payment.getString("status");
                String orderId = payment.optString("order_id", null);

                log.info("💳 Payment ID: {}, Order ID: {}, Status: {}", paymentId, orderId, status);

                if ("COMPLETED".equals(status) && orderId != null) {
                    processCompletedPayment(paymentId, orderId, payment);
                }
            }

            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("❌ Error procesando webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    private void processCompletedPayment(String paymentId, String orderId, JSONObject paymentJson) {
        try {
            // 1. Verificar si ya fue procesado
            if (paymentRepository.existsByTransactionId(paymentId)) {
                log.info("⚠️ Pago ya procesado: {}", paymentId);
                return;
            }

            // 2. Buscar invoice por orderId
            Optional<Invoice> invoiceOpt = invoiceRepository.findByPendingOrderId(orderId);

            if (invoiceOpt.isEmpty()) {
                log.error("❌ No se encontró invoice para Order ID: {}", orderId);
                return;
            }

            Invoice invoice = invoiceOpt.get();

            // 3. Extraer monto
            JSONObject amountMoney = paymentJson.getJSONObject("amount_money");
            long amountCents = amountMoney.getLong("amount");
            BigDecimal amount = BigDecimal.valueOf(amountCents).divide(BigDecimal.valueOf(100));

            // 4. Extraer info de tarjeta
            String cardBrand = null;
            String last4 = null;
            if (paymentJson.has("card_details")) {
                JSONObject cardDetails = paymentJson.getJSONObject("card_details");
                cardBrand = cardDetails.optString("card_brand", null);
                JSONObject card = cardDetails.optJSONObject("card");
                if (card != null) {
                    last4 = card.optString("last_4", null);
                }
            }

            // 5. Fecha del pago
            String createdAt = paymentJson.optString("created_at", null);
            LocalDateTime paymentDate = createdAt != null
                    ? LocalDateTime.ofInstant(Instant.parse(createdAt), ZoneId.systemDefault())
                    : LocalDateTime.now();

            // 6. Registrar pago
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .invoiceId(invoice.getId())
                    .amount(amount)
                    .paymentMethod(PaymentMethod.SQUARE)
                    .transactionId(paymentId)
                    .orderId(orderId)
                    .cardBrand(cardBrand)
                    .last4(last4)
                    .paymentDate(paymentDate)
                    .notes("Pago procesado vía Square Checkout (Webhook)")
                    .createdBy("square_webhook")
                    .build();

            paymentService.createPayment(paymentRequest);

            // 7. Limpiar pendingOrderId
            invoice.setPendingOrderId(null);
            invoiceRepository.save(invoice);

            log.info("✅ Pago registrado vía webhook - Payment ID: {}, Invoice: {}, Monto: ${}",
                    paymentId, invoice.getInvoiceNumber(), amount);

        } catch (Exception e) {
            log.error("❌ Error procesando pago: {}", e.getMessage(), e);
        }
    }
}
