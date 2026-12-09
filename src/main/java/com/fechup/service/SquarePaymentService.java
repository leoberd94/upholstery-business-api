package com.fechup.service;

import com.fechup.Request.PaymentRequest;
import com.fechup.Request.SquareCheckoutRequest;
import com.fechup.Request.SquarePaymentRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.PaymentRepository;
import com.fechup.modelos.Invoice;
import com.fechup.modelos.Payment;
import com.fechup.modelos.PaymentMethod;
import com.fechup.response.PaymentResponse;
import com.squareup.square.SquareClient;
import com.squareup.square.checkout.types.CreatePaymentLinkRequest;
import com.squareup.square.types.*;
import com.squareup.square.core.SquareApiException;
import com.squareup.square.types.Error;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SquarePaymentService {

    private final SquareClient squareClient;
    private final PaymentService paymentService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    @Value("${square.location.id}")
    private String locationId;

    @Value("${square.access.token}")
    private String accessToken;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    /**
     * Procesar pago con Square usando un token (sourceId) del Web SDK
     */
    @Transactional
    public PaymentResponse processPayment(SquarePaymentRequest request) {
        Invoice invoice = invoiceRepository.findById(request.getInvoiceId())
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        try {
            long amountMoneyValue = request.getAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .longValue();

            Money money = Money.builder()
                    .amount(amountMoneyValue)
                    .currency(Currency.USD)
                    .build();

            String idempotencyKey = "PAY-" + invoice.getInvoiceNumber() + "-"
                    + UUID.randomUUID().toString();

            CreatePaymentRequest createPaymentRequest = CreatePaymentRequest.builder()
                    .sourceId(request.getSourceId())
                    .idempotencyKey(idempotencyKey)
                    .amountMoney(money)
                    .locationId(locationId)
                    .note("Pago de Factura #" + invoice.getInvoiceNumber())
                    .build();

            CreatePaymentResponse response = squareClient.payments().create(createPaymentRequest);

            if (response.getErrors().isPresent()) {
                List<Error> errors = response.getErrors().get();
                String errorDetail = (errors.isEmpty() ? "Error desconocido"
                        : String.valueOf(errors.get(0).getDetail()));
                throw new RuntimeException("Error de Square: " + errorDetail);
            }

            com.squareup.square.types.Payment squarePayment = response.getPayment()
                    .orElseThrow(() -> new RuntimeException("No se recibió información del pago"));

            String paymentTransactionId = squarePayment.getId()
                    .orElseThrow(() -> new RuntimeException("No se recibió ID de transacción"));

            log.info("✅ Pago en Square exitoso: {}", paymentTransactionId);

            // Extraer info de la tarjeta
            String cardBrandStr = null;
            String last4Str = null;

            if (squarePayment.getCardDetails().isPresent()) {
                CardPaymentDetails cardDetails = squarePayment.getCardDetails().get();
                if (cardDetails.getCard().isPresent()) {
                    Card card = cardDetails.getCard().get();
                    cardBrandStr = card.getCardBrand().map(Object::toString).orElse(null);
                    last4Str = card.getLast4().orElse(null);
                }
            }

            // Registrar el pago en nuestra BD
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .invoiceId(request.getInvoiceId())
                    .amount(request.getAmount())
                    .paymentMethod(PaymentMethod.SQUARE)
                    .transactionId(paymentTransactionId)
                    .orderId(squarePayment.getOrderId().orElse(null))
                    .receiptUrl(squarePayment.getReceiptUrl().orElse(null))
                    .cardBrand(cardBrandStr)
                    .last4(last4Str)
                    .notes(request.getNote())
                    .createdBy("square_api")
                    .paymentDate(LocalDateTime.now())
                    .build();

            paymentService.createPayment(paymentRequest);

            return paymentRepository.findByInvoiceIdOrderByPaymentDateDesc(request.getInvoiceId())
                    .stream()
                    .findFirst()
                    .map(this::convertToResponse)
                    .orElseThrow(() -> new RuntimeException(
                            "El pago no se pudo guardar en la base de datos local"));

        } catch (SquareApiException e) {
            log.error("❌ Error de Square API: {}", e.getMessage());
            throw new RuntimeException("Error en Square: " + e.getMessage());
        } catch (Exception e) {
            log.error("❌ Error al procesar el pago: {}", e.getMessage());
            throw new RuntimeException("Error inesperado en el pago: " + e.getMessage());
        }
    }

    /**
     * ✅ VERSIÓN CORREGIDA - Crear checkout link para SDK v46
     */
    public String createCheckoutLink(SquareCheckoutRequest request) {
        Invoice invoice = invoiceRepository.findById(request.getInvoiceId())
                .orElseThrow(() -> new RuntimeException("Factura no encontrada"));

        try {
            log.info("🔍 ═══════════════════════════════════════");
            log.info("🔍 CREANDO CHECKOUT LINK (SDK v46)");
            log.info("🔍 Invoice ID: {}", request.getInvoiceId());
            log.info("🔍 Invoice Number: {}", invoice.getInvoiceNumber());
            log.info("🔍 Amount: ${}", request.getAmount());
            log.info("🔍 ═══════════════════════════════════════");

            // 1️⃣ Preparar el monto
            long amountMoneyValue = request.getAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .longValue();

            Money money = Money.builder()
                    .amount(amountMoneyValue)
                    .currency(Currency.USD)
                    .build();

            // 2️⃣ Crear line item LIMPIO
            OrderLineItem lineItem = OrderLineItem.builder()
                    .quantity("1")
                    .name(request.getDescription() != null
                            ? request.getDescription()
                            : "Pago Factura #" + invoice.getInvoiceNumber())
                    .basePriceMoney(money)
                    .build();

            // 3️⃣ Crear Order LIMPIO
            Order order = Order.builder()
                    .locationId(locationId)
                    .lineItems(List.of(lineItem))
                    .referenceId("INV-" + invoice.getInvoiceNumber())
                    .build();

            // 4️⃣ Preparar URL de retorno
            String successUrl = request.getSuccessUrl() != null
                    ? request.getSuccessUrl()
                    : frontendUrl + "/payments/success?invoice=" + invoice.getId();

            // 5️⃣ Configurar opciones del checkout
            CheckoutOptions checkoutOptions = CheckoutOptions.builder()
                    .redirectUrl(successUrl)
                    .allowTipping(false)
                    .build();

            // 6️⃣ CREAR PAYMENT LINK DIRECTAMENTE
            log.info("🔗 Creando payment link...");

            CreatePaymentLinkRequest paymentLinkRequest = CreatePaymentLinkRequest.builder()
                    .idempotencyKey(UUID.randomUUID().toString())
                    .order(order)
                    .checkoutOptions(checkoutOptions)
                    .build();

            CreatePaymentLinkResponse response = squareClient.checkout()
                    .paymentLinks()
                    .create(paymentLinkRequest);

            if (response.getErrors().isPresent()) {
                log.error("❌ Error creando payment link: {}", response.getErrors().get());
                List<Error> errors = response.getErrors().get();
                String errorDetail = errors.isEmpty() ? "Error desconocido"
                        : String.valueOf(errors.get(0).getDetail());
                throw new RuntimeException("Error al crear link: " + errorDetail);
            }

            String url = response.getPaymentLink()
                    .flatMap(PaymentLink::getUrl)
                    .orElseThrow(() -> new RuntimeException("No se recibió URL del link de pago"));

            // 7️⃣ OBTENER EL ORDER ID DEL RESPONSE Y GUARDARLO
            String orderId = response.getPaymentLink()
                    .flatMap(PaymentLink::getOrderId)
                    .orElse(null);

            if (orderId != null) {
                log.info("💾 Guardando Order ID en la invoice: {}", orderId);
                invoice.setPendingOrderId(orderId);
                invoiceRepository.save(invoice);
                log.info("✅ Order ID guardado: {}", orderId);
            }

            log.info("✅ ═══════════════════════════════════════");
            log.info("✅ CHECKOUT LINK CREADO EXITOSAMENTE");
            log.info("✅ URL: {}", url);
            log.info("✅ Order ID: {}", orderId);
            log.info("✅ Invoice: #{}", invoice.getInvoiceNumber());
            log.info("✅ Amount: ${}", request.getAmount());
            log.info("✅ ═══════════════════════════════════════");

            return url;

        } catch (SquareApiException e) {
            log.error("❌ Error de Square API: {}", e.getMessage());
            if (e.errors() != null) {
                e.errors().forEach(error -> log.error("   - Detalle: {}", error.getDetail()));
            }
            throw new RuntimeException("Error en Square: " + e.getMessage());
        } catch (Exception e) {
            log.error("❌ Error inesperado: {}", e.getMessage(), e);
            throw new RuntimeException("No se pudo generar el enlace de pago: " + e.getMessage());
        }
    }

    /**
     * Procesar reembolso en Square
     */
    @Transactional
    public PaymentResponse refundPayment(Long paymentId, BigDecimal amount, String reason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Pago no encontrado"));

        if (payment.getTransactionId() == null) {
            throw new RuntimeException("Este pago no fue procesado por Square");
        }

        if (payment.isRefunded()) {
            throw new RuntimeException("Este pago ya fue reembolsado");
        }

        if (!payment.isSuccessful()) {
            throw new RuntimeException("Solo se pueden reembolsar pagos completados");
        }

        if (amount.compareTo(payment.getAmount()) > 0) {
            throw new RuntimeException("El monto del reembolso no puede ser mayor al pago original");
        }

        try {
            long amountMoneyValue = amount.multiply(BigDecimal.valueOf(100)).longValue();

            Money money = Money.builder()
                    .amount(amountMoneyValue)
                    .currency(Currency.USD)
                    .build();

            RefundPaymentRequest refundRequest = RefundPaymentRequest.builder()
                    .idempotencyKey(UUID.randomUUID().toString())
                    .amountMoney(money)
                    .paymentId(payment.getTransactionId())
                    .reason(reason != null ? reason : "Reembolso solicitado por el administrador")
                    .build();

            RefundPaymentResponse response = squareClient.refunds().refundPayment(refundRequest);

            if (response.getErrors().isPresent()) {
                List<Error> errors = response.getErrors().get();
                String errorDetail = errors.isEmpty() ? "Error desconocido"
                        : String.valueOf(errors.get(0).getDetail());
                throw new RuntimeException("Error de reembolso: " + errorDetail);
            }

            String refundIdResult = response.getRefund()
                    .map(PaymentRefund::getId)
                    .orElseThrow(() -> new RuntimeException("No se recibió ID del reembolso"));

            log.info("✅ Reembolso en Square exitoso: {} para el pago: {}", refundIdResult, paymentId);
            payment.markAsRefunded(refundIdResult);
            paymentRepository.save(payment);

            return convertToResponse(payment);

        } catch (Exception e) {
            log.error("❌ Error en el reembolso: {}", e.getMessage());
            throw new RuntimeException("No se pudo procesar el reembolso: " + e.getMessage());
        }
    }

    /**
     * Verificar el estado de un pago en Square
     */
    public String getPaymentStatus(String transactionId) {
        try {
            GetPaymentsRequest getPaymentRequest = GetPaymentsRequest.builder()
                    .paymentId(transactionId)
                    .build();
            GetPaymentResponse response = squareClient.payments().get(getPaymentRequest);
            return response.getPayment()
                    .flatMap(com.squareup.square.types.Payment::getStatus)
                    .orElse("DESCONOCIDO");
        } catch (Exception e) {
            log.error("❌ Error al obtener estado del pago Square: {}", e.getMessage());
        }
        return "DESCONOCIDO";
    }

    /**
     * Probar la conexión con Square
     */
    public Map<String, Object> testConnection() {
        Map<String, Object> result = new HashMap<>();
        try {
            log.info("🔍 Probando conexión con Square...");
            ListLocationsResponse response = squareClient.locations().list();

            if (response.getErrors().isPresent()) {
                result.put("status", "error");
                result.put("errors", response.getErrors().get());
            } else {
                result.put("status", "ok");
                result.put("locationsCount",
                        response.getLocations().orElse(List.of()).size());
            }
        } catch (SquareApiException e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
            result.put("errors", e.errors());
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * Convertir Payment entity a PaymentResponse
     */
    private PaymentResponse convertToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .invoiceId(payment.getInvoice().getId())
                .invoiceNumber(payment.getInvoice().getInvoiceNumber())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod().name())
                .paymentMethodDisplay(payment.getPaymentMethod().getDisplayName())
                .paymentDate(payment.getPaymentDate())
                .status(payment.getStatus().name())
                .transactionId(payment.getTransactionId())
                .orderId(payment.getOrderId())
                .receiptUrl(payment.getReceiptUrl())
                .cardBrand(payment.getCardBrand())
                .last4(payment.getLast4())
                .cardInfo(payment.getCardInfo())
                .reference(payment.getReference())
                .notes(payment.getNotes())
                .createdBy(payment.getCreatedBy())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}