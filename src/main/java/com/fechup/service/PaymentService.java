package com.fechup.service;

import com.fechup.Request.PaymentRequest;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.interfaces.PaymentRepository;
import com.fechup.modelos.Payment;
import com.fechup.modelos.*;
import com.fechup.response.InvoicePaymentResponse;
import com.fechup.response.PaymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
        private final PaymentRepository paymentRepository;
        private final InvoiceRepository invoiceRepository;
        private final EmailService emailService; // ✅ AÑADIDO
        private final PaymentNotificacionService notificationService;

        /**
         * ✅ VERSIÓN CORREGIDA - Registrar un nuevo pago
         */
        @Transactional
        public PaymentResponse createPayment(PaymentRequest request) {
                log.info("🔵 Iniciando createPayment para invoice {}", request.getInvoiceId());

                // 1. Buscar la invoice
                Invoice invoice = invoiceRepository.findById(request.getInvoiceId())
                                .orElseThrow(() -> new RuntimeException("Invoice not found"));

                log.info("📊 Estado ANTES del pago - Total: {}, Paid: {}, Remaining: {}, Status: {}",
                                invoice.getTotal(),
                                invoice.getPaidAmount(),
                                invoice.getRemainingAmount(),
                                invoice.getStatus());

                // 2. Validar que el monto no exceda lo que falta por pagar
                BigDecimal remainingAmount = invoice.getRemainingAmount();
                if (request.getAmount().compareTo(remainingAmount) > 0) {
                        throw new RuntimeException(
                                        "Payment amount ($" + request.getAmount() +
                                                        ") exceeds remaining amount ($" + remainingAmount + ")");
                }

                // 3. Crear el pago
                Payment payment = Payment.builder()
                                .invoice(invoice)
                                .amount(request.getAmount())
                                .paymentMethod(request.getPaymentMethod())
                                .paymentDate(request.getPaymentDate() != null ? request.getPaymentDate()
                                                : LocalDateTime.now())
                                .status(PaymentStatus.COMPLETED)
                                .transactionId(request.getTransactionId())
                                .orderId(request.getOrderId())
                                .receiptUrl(request.getReceiptUrl())
                                .cardBrand(request.getCardBrand())
                                .last4(request.getLast4())
                                .reference(request.getReference())
                                .notes(request.getNotes())
                                .createdBy(request.getCreatedBy() != null ? request.getCreatedBy() : "system")
                                .build();

                // 4. Validar
                payment.validate();

                // 5. ✅ CRÍTICO: GUARDAR EL PAGO PRIMERO
                payment = paymentRepository.save(payment);
                log.info("💾 Pago guardado en memoria con ID: {}", payment.getId());

                // 6. ✅ CRÍTICO: FLUSH para forzar escritura inmediata en BD
                paymentRepository.flush();
                log.info("✅ Flush ejecutado - pago confirmado en BD");

                // 7. ✅ AHORA SÍ actualizar la invoice (el query verá el pago)
                updateInvoiceAfterPayment(invoice);

                // ✅ NUEVO: Enviar notificación de pago recibido (siempre)
                // Sustituye a la lógica de umbral del 30% para informar saldo pendiente o
                // agradecimiento final
                try {
                        emailService.notificarPagoRecibido(invoice, payment);
                        log.info("✅ Notificación de pago enviada para invoice {}", invoice.getInvoiceNumber());
                } catch (Exception e) {
                        log.error("❌ Error al enviar notificación de pago: {}", e.getMessage());
                        // No fallar el pago si el email falla
                }

                log.info("✅ Payment created successfully: {} for invoice {}",
                                payment.getId(),
                                invoice.getInvoiceNumber());

                return toPaymentResponse(payment);
        }

        /**
         * ✅ Actualizar invoice después de recibir un pago
         * Este método DEBE ser llamado DESPUÉS de hacer flush() del pago
         */
        @Transactional
        public void updateInvoiceAfterPayment(Invoice invoice) {
                log.info("🔄 Actualizando invoice {} después del pago", invoice.getInvoiceNumber());

                // ✅ Calcular el total pagado desde la BD usando el query
                // IMPORTANTE: Este query ahora SÍ incluye el pago recién guardado porque
                // hicimos flush()
                BigDecimal totalPaid = paymentRepository.sumPaidAmountByInvoiceId(invoice.getId());
                if (totalPaid == null) {
                        totalPaid = BigDecimal.ZERO;
                }

                log.info("💰 Total pagado calculado desde BD: {}", totalPaid);
                log.info("💰 Total de la factura: {}", invoice.getTotal());

                // ✅ Actualizar paidAmount
                invoice.setPaidAmount(totalPaid);
                log.info("✅ paidAmount actualizado a: {}", totalPaid);

                // ✅ Calcular remainingAmount
                BigDecimal remaining = invoice.getTotal().subtract(totalPaid);
                invoice.setRemainingAmount(remaining.max(BigDecimal.ZERO));
                log.info("✅ remainingAmount calculado: {}", remaining);

                // ✅ Actualizar status según el saldo pendiente
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                        invoice.setStatus(InvoiceStatus.PAID);
                        if (invoice.getPaidAt() == null) {
                                invoice.setPaidAt(LocalDateTime.now());
                        }
                        log.info("✅ Invoice marcada como PAID");

                } else if (totalPaid.compareTo(BigDecimal.ZERO) > 0) {
                        invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
                        log.info("⚠️ Invoice marcada como PARTIALLY_PAID");
                }

                // ✅ Guardar cambios en la BD
                Invoice savedInvoice = invoiceRepository.save(invoice);
                invoiceRepository.flush(); // Forzar escritura también del invoice

                log.info("✅ Invoice {} actualizada en BD:", savedInvoice.getInvoiceNumber());
                log.info("   - paidAmount: {}", savedInvoice.getPaidAmount());
                log.info("   - remainingAmount: {}", savedInvoice.getRemainingAmount());
                log.info("   - status: {}", savedInvoice.getStatus());
        }

        /**
         * Obtener un pago por ID
         */
        @Transactional(readOnly = true)
        public Object getPaymentById(Long id) {
                Payment payment = paymentRepository.findById(id)
                                .orElseThrow(() -> new RuntimeException("Payment not found"));
                return toPaymentResponse(payment);
        }

        /**
         * Obtener todos los pagos de una invoice
         */
        @Transactional(readOnly = true)
        public List<PaymentResponse> getPaymentsByInvoice(Long invoiceId) {
                return paymentRepository.findByInvoiceIdOrderByPaymentDateDesc(invoiceId)
                                .stream()
                                .map(this::toPaymentResponse)
                                .collect(Collectors.toList());
        }

        /**
         * Obtener resumen completo de pagos de una invoice
         */
        @Transactional(readOnly = true)
        public InvoicePaymentResponse getInvoicePaymentSummary(Long invoiceId) {
                Invoice invoice = invoiceRepository.findById(invoiceId)
                                .orElseThrow(() -> new RuntimeException("Invoice not found"));

                List<Payment> payments = paymentRepository.findByInvoiceIdAndStatus(
                                invoiceId, PaymentStatus.COMPLETED);

                BigDecimal totalPaid = payments.stream()
                                .map(Payment::getAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal remaining = invoice.getTotal().subtract(totalPaid);

                BigDecimal percentage = invoice.getTotal().compareTo(BigDecimal.ZERO) > 0
                                ? totalPaid.divide(invoice.getTotal(), 4, RoundingMode.HALF_UP)
                                                .multiply(BigDecimal.valueOf(100))
                                : BigDecimal.ZERO;

                Payment lastPayment = paymentRepository
                                .findFirstByInvoiceIdAndStatusOrderByPaymentDateDesc(
                                                invoiceId, PaymentStatus.COMPLETED)
                                .orElse(null);

                boolean isOverdue = invoice.getDueDate().isBefore(LocalDate.now())
                                && remaining.compareTo(BigDecimal.ZERO) > 0;

                InvoicePaymentResponse build = InvoicePaymentResponse.builder()
                                .invoiceId(invoice.getId())
                                .invoiceNumber(invoice.getInvoiceNumber())
                                .customerName(invoice.getCustomer().getNameCustomer())
                                .customerEmail(invoice.getCustomer().getEmailCustomer())
                                .totalAmount(invoice.getTotal())
                                .paidAmount(totalPaid)
                                .remainingAmount(remaining)
                                .paymentPercentage(percentage.setScale(2, RoundingMode.HALF_UP))
                                .status(invoice.getStatus().name())
                                .statusDisplay(getStatusDisplay(invoice.getStatus()))
                                .issueDate(invoice.getIssueDate())
                                .dueDate(invoice.getDueDate())
                                .isOverdue(isOverdue)
                                .paymentCount(payments.size())
                                .payments(payments.stream()
                                                .map(this::toPaymentResponse)
                                                .collect(Collectors.toList()))
                                .lastPaymentDate(lastPayment != null ? lastPayment.getPaymentDate() : null)
                                .lastPaymentAmount(lastPayment != null ? lastPayment.getAmount() : null)
                                .build();
                return build;
        }

        /**
         * Marcar un pago como fallido
         */
        @Transactional
        public PaymentResponse markPaymentAsFailed(Long paymentId, String reason) {
                Payment payment = paymentRepository.findById(paymentId)
                                .orElseThrow(() -> new RuntimeException("Payment not found"));

                payment.markAsFailed(reason);
                payment = paymentRepository.save(payment);
                paymentRepository.flush();

                // Recalcular invoice
                updateInvoiceAfterPayment(payment.getInvoice());

                return toPaymentResponse(payment);
        }

        /**
         * Procesar reembolso
         */
        @Transactional
        public Object refundPayment(Long paymentId, String refundId) {
                Payment payment = paymentRepository.findById(paymentId)
                                .orElseThrow(() -> new RuntimeException("Payment not found"));

                if (payment.getStatus() != PaymentStatus.COMPLETED) {
                        throw new RuntimeException("Only completed payments can be refunded");
                }

                payment.markAsRefunded(refundId);
                payment = paymentRepository.save(payment);
                paymentRepository.flush();

                // Recalcular invoice
                updateInvoiceAfterPayment(payment.getInvoice());

                log.info("✅ Payment {} refunded. Refund ID: {}", paymentId, refundId);

                return toPaymentResponse(payment);
        }

        /**
         * Verificar si un transactionId ya existe
         */
        public boolean transactionExists(String transactionId) {
                return paymentRepository.existsByTransactionId(transactionId);
        }

        // ==================== MÉTODOS AUXILIARES ====================

        private PaymentResponse toPaymentResponse(Payment payment) {
                return PaymentResponse.builder()
                                .id(payment.getId())
                                .invoiceId(payment.getInvoice().getId())
                                .invoiceNumber(payment.getInvoice().getInvoiceNumber())
                                .amount(payment.getAmount())
                                .paymentMethod(payment.getPaymentMethod().name())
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

        private String getStatusDisplay(InvoiceStatus status) {
                return status.getDisplayName();
        }
}