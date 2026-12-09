package com.fechup.service;

import com.fechup.Request.PaymentRequest;
import com.fechup.Request.SquareCheckoutRequest;
import com.fechup.Request.SquarePaymentRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.PaymentRepository;
import com.fechup.modelos.Invoice;
import com.fechup.modelos.PaymentMethod;
import com.fechup.response.InvoiceResponse;
import com.fechup.response.PaymentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublicPaymentService {
    private static final String SQUARE_API_BASE_URL = "https://connect.squareup.com";

    private final InvoiceRepository invoiceRepository;
    private final SquarePaymentService squarePaymentService;
    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${square.access.token}")
    private String squareAccessToken;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByToken(String token) {
        Invoice invoice = invoiceRepository.findByPublicPaymentToken(token)
                .or(() -> invoiceRepository.findByTrackingToken(token))
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        if (invoice.isPaymentTokenExpired()) {
            throw new RuntimeException("El enlace de pago ha expirado");
        }

        return invoiceService.toResponse(invoice);
    }

    @Transactional
    public String createPublicCheckoutLink(String token) {
        return createPublicCheckoutLink(token, null);
    }

    @Transactional
    public String createPublicCheckoutLink(String token, BigDecimal customAmount) {
        log.info("🚀 === INICIO createPublicCheckoutLink ===");
        log.info("🚀 Token: {}", token);
        log.info("🚀 Custom amount: {}", customAmount);

        Invoice invoice = invoiceRepository.findByPublicPaymentToken(token)
                .or(() -> invoiceRepository.findByTrackingToken(token))
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        BigDecimal remainingAmount = invoice.getRemainingAmount();

        log.info("🚀 Invoice ID: {}", invoice.getId());
        log.info("🚀 Invoice Number: {}", invoice.getInvoiceNumber());
        log.info("🚀 Invoice Total: {}", invoice.getTotal());
        log.info("🚀 Invoice Remaining Amount: {}", remainingAmount);
        log.info("🚀 Invoice Paid Amount: {}", invoice.getPaidAmount());

        if (remainingAmount == null || remainingAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Esta factura ya está pagada o no tiene saldo");
        }

        // ⭐ NUEVO: Detectar si es el PRIMER pago
        boolean isFirstPayment = invoice.getPaidAmount() == null
                || invoice.getPaidAmount().compareTo(BigDecimal.ZERO) == 0;

        log.info("🚀 ¿Es el primer pago? {}", isFirstPayment);

        // ⭐ SOLO calcular mínimo del 30% si es el PRIMER pago
        BigDecimal minimumPayment = null;
        if (isFirstPayment) {
            minimumPayment = invoice.getTotal().multiply(new BigDecimal("0.50"))
                    .setScale(2, RoundingMode.HALF_UP);
            log.info("🚀 Primer pago - Mínimo requerido (30%): ${}", minimumPayment);
        } else {
            log.info("🚀 Pago subsecuente - Sin mínimo requerido");
        }

        // ✅ REDONDEAR customAmount a 2 decimales
        BigDecimal amountToPay;
        if (customAmount != null) {
            amountToPay = customAmount.setScale(2, RoundingMode.HALF_UP);
            log.info("🚀 Amount redondeado de {} a {}", customAmount, amountToPay);
        } else {
            amountToPay = remainingAmount;
        }

        log.info("🚀 Amount to pay FINAL: {}", amountToPay);

        long amountInCents = amountToPay.multiply(new BigDecimal("100")).longValue();
        long remainingInCents = remainingAmount.multiply(new BigDecimal("100")).longValue();

        log.info("🚀 Validación en centavos:");
        log.info("   - Amount to pay: {} centavos (${}) ", amountInCents, amountToPay);
        log.info("   - Remaining: {} centavos (${})", remainingInCents, remainingAmount);

        // ⭐ VALIDACIÓN CONDICIONAL según si es primer pago o no
        if (customAmount != null) {
            // Validar que el monto sea mayor a cero
            if (amountInCents <= 0) {
                throw new RuntimeException("El monto debe ser mayor a $0.00");
            }

            // ⭐ SOLO validar 30% si es el PRIMER pago
            if (isFirstPayment && minimumPayment != null) {
                long minimumInCents = minimumPayment.multiply(new BigDecimal("100")).longValue();

                if (amountInCents < minimumInCents) {
                    log.error("❌ PRIMER PAGO - VALIDACIÓN FALLIDA: {} < {}", amountInCents, minimumInCents);
                    throw new RuntimeException(String.format(
                            "El primer pago debe ser mínimo del 50%% ($%.2f). Tu pago de $%.2f es insuficiente",
                            minimumPayment, amountToPay
                    ));
                }

                log.info("✅ PRIMER PAGO - VALIDACIÓN OK: {} >= {}", amountInCents, minimumInCents);
            } else {
                // Pagos subsecuentes: solo verificar que no exceda el remaining (opcional)
                log.info("✅ PAGO SUBSECUENTE - Sin restricción de monto mínimo");
            }

            // ✅ Permitir sobrepagos (ya estaba comentado)
            // Si NO quieres permitir sobrepagos, descomenta esto:
        /*
        if (amountInCents > remainingInCents) {
            throw new RuntimeException(String.format(
                    "El monto de $%.2f excede lo que falta por pagar ($%.2f)",
                    amountToPay, remainingAmount
            ));
        }
        */
        }

        SquareCheckoutRequest request = SquareCheckoutRequest.builder()
                .invoiceId(invoice.getId())
                .amount(amountToPay)
                .description("Pago de Factura #" + invoice.getInvoiceNumber())
                .successUrl(frontendUrl + "/payments/success?token=" + token)
                .cancelUrl(frontendUrl + "/payments/cancel?token=" + token)
                .build();

        log.info("🚀 SquareCheckoutRequest.amount ANTES de enviar: {}", request.getAmount());

        String checkoutUrl = squarePaymentService.createCheckoutLink(request);

        log.info("🚀 Checkout URL: {}", checkoutUrl);
        log.info("🚀 === FIN createPublicCheckoutLink ===");

        return checkoutUrl;
    }

    @Transactional
    public PaymentResponse processPublicPayment(String token, SquarePaymentRequest request) {
        Invoice invoice = invoiceRepository.findByPublicPaymentToken(token)
                .or(() -> invoiceRepository.findByTrackingToken(token))
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        if (invoice.isPaymentTokenExpired()) {
            throw new RuntimeException("El enlace de pago ha expirado");
        }

        if (invoice.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Esta factura ya está pagada");
        }

        if (request.getAmount().compareTo(invoice.getRemainingAmount()) > 0) {
            throw new RuntimeException("El monto excede lo que falta por pagar");
        }

        request.setInvoiceId(invoice.getId());
        return squarePaymentService.processPayment(request);
    }

    @Transactional  // ✅ CRÍTICO: Este @Transactional es ESENCIAL
    public Map<String, Object> handlePaymentSuccess(String token, String transactionId) {
        log.info("🎯 === handlePaymentSuccess INICIADO ===");
        log.info("🎯 Token: {}", token);
        log.info("🎯 Transaction ID recibido: {}", transactionId);

        Invoice invoice = invoiceRepository.findByPublicPaymentToken(token)
                .or(() -> invoiceRepository.findByTrackingToken(token))
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        log.info("✅ Invoice encontrada: ID={}, Number={}", invoice.getId(), invoice.getInvoiceNumber());
        log.info("📦 Order ID guardado en invoice: {}", invoice.getPendingOrderId());

        String orderIdToSearch = invoice.getPendingOrderId();

        if (orderIdToSearch == null || orderIdToSearch.isEmpty()) {
            log.error("❌ No hay Order ID en la invoice");
            return buildErrorResponse(invoice);
        }

        log.info("🔍 Buscando pago para Order ID: {}", orderIdToSearch);

        if (paymentRepository.existsByOrderId(orderIdToSearch)) {
            log.info("✅ Pago ya existe para este Order ID");
            // Recargar invoice actualizada
            invoice = invoiceRepository.findById(invoice.getId())
                    .orElseThrow(() -> new RuntimeException("Factura no encontrada"));
            return buildSuccessResponse(invoice);
        }

        log.info("🚀 Pago NO existe, buscando en Square Orders API...");

        try {
            String url = SQUARE_API_BASE_URL + "/v2/orders/" + orderIdToSearch;

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + squareAccessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Square-Version", "2024-12-18");

            HttpEntity<String> entity = new HttpEntity<>(headers);

            log.info("📡 Llamando a Square Orders API: {}", url);

            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode jsonResponse = objectMapper.readTree(response.getBody());
                JsonNode order = jsonResponse.get("order");

                if (order != null && order.has("tenders")) {
                    JsonNode tenders = order.get("tenders");

                    if (tenders.isArray() && tenders.size() > 0) {
                        JsonNode tender = tenders.get(0);

                        String realPaymentId = tender.has("payment_id")
                                ? tender.get("payment_id").asText()
                                : null;

                        log.info("✅ Payment ID encontrado: {}", realPaymentId);

                        long amountCents = tender.get("amount_money").get("amount").asLong();
                        BigDecimal actualAmount = BigDecimal.valueOf(amountCents)
                                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

                        log.info("💰 Monto pagado: ${}", actualAmount);

                        String cardBrand = null;
                        String last4 = null;

                        if (tender.has("card_details")) {
                            JsonNode cardDetails = tender.get("card_details");
                            if (cardDetails.has("card")) {
                                JsonNode card = cardDetails.get("card");
                                cardBrand = card.has("card_brand") ? card.get("card_brand").asText() : null;
                                last4 = card.has("last_4") ? card.get("last_4").asText() : null;
                            }
                        }

                        log.info("💳 Card: {} **** {}", cardBrand, last4);
                        log.info("🔵 Creando PaymentRequest con invoiceId: {}", invoice.getId());

                        PaymentRequest paymentRequest = PaymentRequest.builder()
                                .invoiceId(invoice.getId())
                                .amount(actualAmount)
                                .paymentMethod(PaymentMethod.SQUARE)
                                .transactionId(realPaymentId)
                                .orderId(orderIdToSearch)
                                .cardBrand(cardBrand)
                                .last4(last4)
                                .notes("Pago realizado vía Square Checkout")
                                .createdBy("square_checkout")
                                .paymentDate(LocalDateTime.now())
                                .build();

                        log.info("🔵 PaymentRequest.invoiceId: {}", paymentRequest.getInvoiceId());

                        PaymentResponse createdPayment = paymentService.createPayment(paymentRequest);

                        log.info("✅ PAGO REGISTRADO:");
                        log.info("   - Payment ID: {}", createdPayment.getId());
                        log.info("   - Transaction ID: {}", realPaymentId);
                        log.info("   - Amount: ${}", actualAmount);
                    }
                }
            }

        } catch (Exception e) {
            log.error("❌ ERROR: {}", e.getMessage(), e);
        }

        // Recargar invoice
        invoice = invoiceRepository.findById(invoice.getId())
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        return buildSuccessResponse(invoice);
    }

    private Map<String, Object> buildSuccessResponse(Invoice invoice) {
        log.info("📊 Invoice final:");
        log.info("   - Status: {}", invoice.getStatus());
        log.info("   - Total: ${}", invoice.getTotal());
        log.info("   - Paid: ${}", invoice.getPaidAmount());
        log.info("   - Remaining: ${}", invoice.getRemainingAmount());

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("invoiceNumber", invoice.getInvoiceNumber());
        response.put("invoiceStatus", invoice.getStatus());
        response.put("totalAmount", invoice.getTotal());
        response.put("paidAmount", invoice.getPaidAmount());
        response.put("remainingAmount", invoice.getRemainingAmount());
        response.put("message", "Pago procesado exitosamente");

        return response;
    }

    private Map<String, Object> buildErrorResponse(Invoice invoice) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "error");
        response.put("invoiceNumber", invoice.getInvoiceNumber());
        response.put("message", "No se pudo verificar el pago");
        return response;
    }
}