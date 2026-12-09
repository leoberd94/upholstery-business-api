package com.fechup.service;

import com.fechup.modelos.*;
import com.fechup.Request.SendEmailRequest;
import com.fechup.interfaces.EmailTrackingRepository;
import com.fechup.interfaces.EstimateRepository;
import com.fechup.interfaces.InvoiceRepository;
import com.fechup.response.EmailTrackingResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;



@Slf4j
@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private EmailTrackingRepository emailTrackingRepository;

    @Autowired
    private EstimateRepository estimateRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${notification.email:${spring.mail.username}}")
    private String notificationEmail;

    @Value("${app.frontend-url:https://example.com}")
    private String frontendUrl;

    @Value("${app.backend-url:https://YOUR_GATEWAY_HOST}")
    private String backendUrl;


    private String getLogoUrl() {
        return backendUrl + "/images/logo.png";
    }
    // ==================== TUS MÉTODOS ORIGINALES ====================

    public void notificarNuevaCotizacion(FormularioCotizacion quote) {
        try {
            String subject = "🆕 Nueva Cotización - " + quote.getServiceType();
            String content = String.format("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <style>
                            body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                            .header { background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                                      color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                            .content { background: #f9f9f9; padding: 30px; border-radius: 0 0 10px 10px; }
                            .info-row { background: white; padding: 15px; margin: 10px 0; border-radius: 5px;
                                        border-left: 4px solid #667eea; }
                            .label { font-weight: bold; color: #667eea; }
                            .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <div class="header">
                                <h1>🆕 Nueva Cotización Recibida</h1>
                            </div>
                            <div class="content">
                                <div class="info-row">
                                    <span class="label">👤 Cliente:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📧 Email:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📱 Teléfono:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">🔧 Servicio:</span> %s
                                </div>
                                %s
                            </div>
                            <div class="footer">
                                <p>Revisa el panel de administración para más detalles</p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """,
                    quote.getFullName(),
                    quote.getEmail(),
                    quote.getPhone(),
                    quote.getServiceType(),
                    (quote.getDescription() != null && !quote.getDescription().isEmpty())
                            ? String.format("<div class=\"info-row\"><span class=\"label\">📝 Mensaje:</span> %s</div>",
                                    quote.getDescription())
                            : "");

            enviarEmail(notificationEmail, subject, content);
            log.info("✅ Notificación de cotización enviada");

        } catch (Exception e) {
            log.error("❌ Error al enviar notificación de cotización: {}", e.getMessage());
        }
    }

    public void notificarNuevoContacto(contacts contact) {
        try {
            String subject = "📬 Nuevo Mensaje de Contacto";
            String content = String.format("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <style>
                            body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                            .header { background: linear-gradient(135deg, #4facfe 0%%, #00f2fe 100%%);
                                      color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                            .content { background: #f9f9f9; padding: 30px; border-radius: 0 0 10px 10px; }
                            .info-row { background: white; padding: 15px; margin: 10px 0; border-radius: 5px;
                                        border-left: 4px solid #4facfe; }
                            .label { font-weight: bold; color: #4facfe; }
                            .mensaje { background: white; padding: 20px; margin: 10px 0; border-radius: 5px;
                                       border: 2px solid #4facfe; white-space: pre-wrap; }
                            .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <div class="header">
                                <h1>📬 Nuevo Mensaje de Contacto</h1>
                            </div>
                            <div class="content">
                                <div class="info-row">
                                    <span class="label">👤 Nombre:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📧 Email:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📱 Teléfono:</span> %s
                                </div>
                                <div class="mensaje">
                                    <strong>💬 Mensaje:</strong><br><br>%s
                                </div>
                            </div>
                            <div class="footer">
                                <p>Revisa el panel de administración para responder</p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """,
                    contact.getNombre(),
                    contact.getEmail(),
                    contact.getPhone() != null ? contact.getPhone() : "No proporcionado",
                    contact.getMensaje());

            enviarEmail(notificationEmail, subject, content);
            log.info("✅ Notificación de contacto enviada");

        } catch (Exception e) {
            log.error("❌ Error al enviar notificación de contacto: {}", e.getMessage());
        }
    }

    public void notificarNuevaCita(AgendarCitas cita) {
        try {
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");

            String subject = "🆕 Nueva Cita Agendada - " + cita.getServicioCita();
            String content = String.format("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <style>
                            body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                            .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                            .header { background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                                      color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                            .content { background: #f9f9f9; padding: 30px; border-radius: 0 0 10px 10px; }
                            .info-row { background: white; padding: 15px; margin: 10px 0; border-radius: 5px;
                                        border-left: 4px solid #667eea; }
                            .label { font-weight: bold; color: #667eea; }
                            .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <div class="header">
                                <h1>🆕 Nueva Cita Agendada</h1>
                            </div>
                            <div class="content">
                                <div class="info-row">
                                    <span class="label">👤 Cliente:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📧 Email:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📱 Teléfono:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">🔧 Servicio:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">📅 Fecha:</span> %s
                                </div>
                                <div class="info-row">
                                    <span class="label">🕐 Hora:</span> %s
                                </div>
                                %s
                                %s
                            </div>
                            <div class="footer">
                                <p>La cita se agregó automáticamente a Google Calendar</p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """,
                    cita.getNombreCliente(),
                    cita.getEmailCliente(),
                    cita.getTelefonoCliente(),
                    cita.getServicioCita(),
                    cita.getFecha().format(dateFormatter),
                    cita.getHora().format(timeFormatter),
                    (cita.getDireccion() != null && !cita.getDireccion().isEmpty())
                            ? String.format(
                                    "<div class=\"info-row\"><span class=\"label\">📍 Dirección:</span> %s</div>",
                                    construirDireccion(cita))
                            : "",
                    (cita.getMensaje() != null && !cita.getMensaje().isEmpty())
                            ? String.format("<div class=\"info-row\"><span class=\"label\">📝 Mensaje:</span> %s</div>",
                                    cita.getMensaje())
                            : "");

            enviarEmail(notificationEmail, subject, content);
            log.info("✅ Notificación de cita enviada");

        } catch (Exception e) {
            log.error("❌ Error al enviar notificación de cita: {}", e.getMessage());
        }
    }

    // ==========================================
    // ✅ NUEVO - FASE 1: NOTIFICACIÓN UMBRAL 50%
    // ==========================================

    /**
     * ✅ NUEVO: Notifica al cliente cuando se alcanza el 50% de pago
     *
     * Se integra perfectamente con tu código existente.
     * Usa el mismo estilo de tus otros emails.
     */

    public void notificarPagoAlcanzadoUmbral(Invoice invoice, Payment payment) {
        try {
            BigDecimal percentage = invoice.getPaidAmount()
                    .divide(invoice.getTotal(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(invoice.getCustomer().getEmailCustomer());
            helper.setSubject("Your invoice is ready!"); // ✅ MISMO SUBJECT

            String htmlContent = buildModernInvoiceEmailHtml(invoice, payment, percentage);
            helper.setText(htmlContent, true);

            mailSender.send(message);

            log.info("✅ Email de factura enviado a: {}",
                    invoice.getCustomer().getEmailCustomer());
        } catch (MessagingException e) {
            log.error("❌ Error enviando email de factura: {}", e.getMessage());
            throw new RuntimeException("Error enviando email: " + e.getMessage());
        }
    }

    private String buildModernInvoiceEmailHtml(Invoice invoice, Payment payment, BigDecimal percentage) {
        String viewPayUrl = frontendUrl + "/view/invoice/" + invoice.getTrackingToken();
        String downloadPdfUrl = backendUrl + "/public/invoices/" + invoice.getTrackingToken() + "/download";
        String logoSrc = getLogoUrl();

        return String.format(
                """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <style>
                                body {
                                    margin: 0;
                                    padding: 0;
                                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
                                    background-color: #1a1a1a;
                                    color: #ffffff;
                                }
                                .email-container {
                                    max-width: 600px;
                                    margin: 0 auto;
                                    background-color: #1a1a1a;
                                }
                                .logo-section {
                                    text-align: center;
                                    padding: 40px 20px 30px;
                                }
                                .logo-box {
                                    display: inline-block;
                                    background-color: #ffffff;
                                    padding: 20px;
                                    border-radius: 8px;
                                }
                                .logo-text {
                                    font-size: 32px;
                                    font-weight: 700;
                                    color: #000000;
                                    margin: 0;
                                    letter-spacing: -0.5px;
                                }
                                .main-heading {
                                    text-align: center;
                                    font-size: 28px;
                                    font-weight: 600;
                                    margin: 30px 0 10px;
                                    color: #ffffff;
                                }
                                .balance-label {
                                    text-align: center;
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    margin: 10px 0 5px;
                                    text-transform: uppercase;
                                    letter-spacing: 1px;
                                }
                                .balance-amount {
                                    text-align: center;
                                    font-size: 48px;
                                    font-weight: 700;
                                    margin: 5px 0 30px;
                                    color: #ffffff;
                                }
                                .cta-button {
                                    text-align: center;
                                    margin: 30px 0;
                                }
                                .cta-button a {
                                    display: inline-block;
                                    background-color: #EE786B;
                                    color: #ffffff;
                                    text-decoration: none;
                                    padding: 16px 48px;
                                    border-radius: 8px;
                                    font-size: 16px;
                                    font-weight: 600;
                                    transition: background-color 0.3s;
                                }
                                .cta-button a:hover {
                                    background-color: #dc6a5e;
                                }
                                .payment-methods {
                                    text-align: center;
                                    padding: 20px;
                                    display: flex;
                                    justify-content: center;
                                    gap: 10px;
                                    flex-wrap: wrap;
                                }
                                .payment-icon {
                                    display: inline-block;
                                    border: 2px solid #404040;
                                    border-radius: 6px;
                                    padding: 8px 12px;
                                    background-color: transparent;
                                }
                                .divider {
                                    height: 1px;
                                    background-color: #333333;
                                    margin: 30px 40px;
                                }
                                .message-section {
                                    padding: 0 40px;
                                    text-align: center;
                                    font-size: 15px;
                                    line-height: 1.6;
                                    color: #cccccc;
                                }
                                .footer-section {
                                    padding: 30px 40px;
                                    text-align: center;
                                }
                                .company-name {
                                    font-size: 16px;
                                    font-weight: 600;
                                    margin: 10px 0;
                                    color: #ffffff;
                                }
                                .company-details {
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    line-height: 1.8;
                                    margin: 5px 0;
                                }
                                .warning-box {
                                    background-color: #2a2a2a;
                                    border-left: 3px solid #EE786B;
                                    padding: 15px 20px;
                                    margin: 30px 40px;
                                    border-radius: 4px;
                                    font-size: 13px;
                                    color: #cccccc;
                                    line-height: 1.6;
                                }
                                @media only screen and (max-width: 600px) {
                                    .main-heading { font-size: 24px; }
                                    .balance-amount { font-size: 40px; }
                                    .message-section, .footer-section, .warning-box {
                                        padding-left: 20px;
                                        padding-right: 20px;
                                    }
                                    .divider { margin-left: 20px; margin-right: 20px; }
                                }
                            </style>
                        </head>
                        <body>
                            <div class="email-container">
                                <!-- Logo Section -->
                                <div class="logo-section">
                                    <div class="logo-box">
                                       <img src="%s" alt="Company Logo" style="max-height: 55px; width: auto; display: block; margin: 0 auto;" />
                                    </div>
                                </div>

                                <!-- Main Content -->
                                <h2 class="main-heading">Your invoice is ready!</h2>

                                <p class="balance-label">BALANCE DUE</p>
                                <p class="balance-amount">%s</p>

                                <!-- CTA Button -->
                                <div class="cta-button">
                                                              <a href="%s" style="background-color: #EE786B;">View and pay</a>
                                                              <a href="%s" style="background-color: #404040;">Download PDF</a>
                                                          </div>

                                <!-- Payment Methods -->
                                <div class="payment-methods">
                                    <span class="payment-icon" style="color: #1A1F71; font-weight: 700; font-size: 16px;">VISA</span>
                                    <span class="payment-icon" style="color: #EB001B; font-weight: 700; font-size: 14px;">●●</span>
                                    <span class="payment-icon" style="color: #FF6000; font-weight: 700; font-size: 12px;">DISCOVER</span>
                                    <span class="payment-icon" style="color: #fff; font-weight: 600; font-size: 12px;">BANK</span>
                                    <span class="payment-icon" style="color: #003087; font-weight: 700; font-size: 12px;">PayPal</span>
                                    <span class="payment-icon" style="color: #00D4FF; font-weight: 700; font-size: 12px;">VENMO</span>
                                </div>

                                <!-- Divider -->
                                <div class="divider"></div>

                                <!-- Message Section -->
                                <div class="message-section">
                                    <p>We appreciate your business. Please find your invoice details here.
                                    Feel free to contact us if you have any questions.</p>

                                    <p style="margin-top: 25px;"><strong>Have a great day!</strong></p>
                                    <p style="margin-top: 5px;"><strong>Upholstery Co LLC</strong></p>
                                </div>

                                <!-- Footer -->
                                <div class="footer-section">
                                    <p class="company-name">Upholstery Co LLC</p>
                                    <p class="company-details">3517 Dora St</p>
                                    <p class="company-details">Fort Myers, FL 33916-5745</p>
                                    <p class="company-details" style="margin-top: 15px;">
                                        <a href="mailto:customerservice@example.com" style="color: #EE786B; text-decoration: none;">customerservice@example.com</a>
                                    </p>
                                    <p class="company-details">+1 (239) 271-9356</p>
                                    <p class="company-details">
                                        <a href="%s" style="color: #EE786B; text-decoration: none;">https://example.com/</a>
                                    </p>
                                </div>

                                <!-- Security Warning -->
                                <div class="warning-box">
                                    If you receive an email that seems fraudulent, please check with the business owner
                                    before paying, or you can forward the email to
                                    <a href="mailto:security@intuit.com" style="color: #EE786B; text-decoration: none;">security@intuit.com</a>
                                    so we can look into it. Read more at
                                    <a href="https://security.intuit.com" style="color: #EE786B; text-decoration: none;">security.intuit.com</a>.
                                </div>
                            </div>
                        </body>
                        </html>
                        """,
                logoSrc,                                      // Logo Base64
                formatCurrency(invoice.getRemainingAmount()), // Balance due
                viewPayUrl,                                   // View and pay button
                downloadPdfUrl,                               // Download PDF button
                frontendUrl
        );
    }

    /**
     * ✅ Calcula el porcentaje de pago
     */
    private BigDecimal calculatePaymentPercentage(BigDecimal paidAmount, BigDecimal totalAmount) {
        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return paidAmount
                .divide(totalAmount, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * ✅ Formatea un monto en formato de moneda USD
     */
    private String formatCurrency(BigDecimal amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
        return formatter.format(amount);
    }

    /**
     * ✅ Obtiene el display name del método de pago
     */
    private String getPaymentMethodDisplay(Payment payment) {
        if (payment.getCardBrand() != null && payment.getLast4() != null) {
            return payment.getCardBrand() + " •••• " + payment.getLast4();
        }
        return payment.getPaymentMethod().toString();
    }

    // ==================== MÉTODOS PARA INVOICES/ESTIMATES (SIN CAMBIOS)
    // ====================

    @Transactional
    public EmailTrackingResponse sendEstimate(Long estimateId, SendEmailRequest request) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        String trackingToken = estimate.getTrackingToken();

        // ✅ BUSCAR O CREAR
        EmailTracking tracking = emailTrackingRepository
                .findByTrackingToken(trackingToken)
                .orElseGet(() -> EmailTracking.builder()
                        .trackingToken(trackingToken)
                        .documentType(DocumentTypeEnum.ESTIMATE)
                        .documentId(estimateId)
                        .build());

        // ✅ ACTUALIZAR
        tracking.setRecipientEmail(request.getRecipientEmail() != null ? request.getRecipientEmail()
                : estimate.getCustomer().getEmailCustomer());
        tracking.setSubject(request.getSubject() != null ? request.getSubject() : "Your estimate is ready!"); // ⬅️
                                                                                                              // NUEVO
                                                                                                              // SUBJECT
        tracking.setStatus(EmailStatus.PENDING);

        tracking = emailTrackingRepository.save(tracking);

        // ✅ USAR EL TEMPLATE MODERNO EN LUGAR DEL VIEJO
        String emailBody = buildModernEstimateEmailHtml(estimate); // ⬅️ AQUÍ ESTÁ EL CAMBIO

        try {
            enviarEmail(tracking.getRecipientEmail(), tracking.getSubject(), emailBody);

            tracking.setStatus(EmailStatus.SENT);
            tracking.setSentAt(LocalDateTime.now());

            estimate.setSentAt(LocalDateTime.now());
            estimate.setStatus(EstimateStatus.SENT);
            estimateRepository.save(estimate);

            log.info("✅ Estimate email sent: {}", estimate.getEstimateNumber());

        } catch (Exception e) {
            tracking.setStatus(EmailStatus.FAILED);
            tracking.setErrorMessage(e.getMessage());
            log.error("❌ Failed to send estimate email: {}", e.getMessage());
        }

        tracking = emailTrackingRepository.save(tracking);
        return toEmailTrackingResponse(tracking);
    }

    @Transactional
    public EmailTrackingResponse sendInvoice(Long invoiceId, SendEmailRequest request) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        String trackingToken = invoice.getTrackingToken();

        // ✅ BUSCAR SI YA EXISTE UN TRACKING, SI NO, CREAR UNO NUEVO
        EmailTracking tracking = emailTrackingRepository
                .findByTrackingToken(trackingToken)
                .orElseGet(() -> EmailTracking.builder()
                        .trackingToken(trackingToken)
                        .documentType(DocumentTypeEnum.INVOICE)
                        .documentId(invoiceId)
                        .build());

        // ✅ ACTUALIZAR LA INFORMACIÓN DEL ENVÍO (permite reenvíos)
        tracking.setRecipientEmail(request.getRecipientEmail() != null ? request.getRecipientEmail()
                : invoice.getCustomer().getEmailCustomer());
        tracking.setSubject(request.getSubject() != null ? request.getSubject() : "Your invoice is ready!"); // ⬅️
                                                                                                             // CAMBIÉ
                                                                                                             // EL
                                                                                                             // SUBJECT
        tracking.setStatus(EmailStatus.PENDING);

        tracking = emailTrackingRepository.save(tracking);

        // ✅ USAR EL TEMPLATE MODERNO EN LUGAR DEL VIEJO
        BigDecimal percentage = calculatePaymentPercentage(
                invoice.getPaidAmount(),
                invoice.getTotal());

        String emailBody = buildModernInvoiceEmailHtml(invoice, null, percentage); // ⬅️ AQUÍ ESTÁ EL CAMBIO

        try {
            enviarEmail(tracking.getRecipientEmail(), tracking.getSubject(), emailBody);

            tracking.setStatus(EmailStatus.SENT);
            tracking.setSentAt(LocalDateTime.now());

            invoice.setSentAt(LocalDateTime.now());
            invoice.setStatus(InvoiceStatus.SENT);
            invoiceRepository.save(invoice);

            log.info("✅ Invoice email sent: {}", invoice.getInvoiceNumber());

        } catch (Exception e) {
            tracking.setStatus(EmailStatus.FAILED);
            tracking.setErrorMessage(e.getMessage());
            log.error("❌ Failed to send invoice email: {}", e.getMessage());
        }

        tracking = emailTrackingRepository.save(tracking);
        return toEmailTrackingResponse(tracking);
    }

    @Transactional
    public void trackEmailOpen(String trackingToken, String userAgent, String ipAddress) {
        emailTrackingRepository.findByTrackingToken(trackingToken).ifPresent(tracking -> {
            tracking.markAsOpened(userAgent, ipAddress);
            emailTrackingRepository.save(tracking);

            if (tracking.getDocumentType() == DocumentTypeEnum.ESTIMATE) {
                estimateRepository.findByTrackingToken(trackingToken).ifPresent(estimate -> {
                    if (estimate.getViewedAt() == null) {
                        estimate.setViewedAt(LocalDateTime.now());
                        if (estimate.getStatus() == EstimateStatus.SENT) {
                            estimate.setStatus(EstimateStatus.VIEWED);
                        }
                        estimateRepository.save(estimate);
                    }
                });
            } else if (tracking.getDocumentType() == DocumentTypeEnum.INVOICE) {
                invoiceRepository.findByTrackingToken(trackingToken).ifPresent(invoice -> {
                    if (invoice.getViewedAt() == null) {
                        invoice.setViewedAt(LocalDateTime.now());
                        if (invoice.getStatus() == InvoiceStatus.SENT) {
                            invoice.setStatus(InvoiceStatus.VIEWED);
                        }
                        invoiceRepository.save(invoice);
                    }
                });
            }
        });
    }

    // ==================== MÉTODOS AUXILIARES (SIN CAMBIOS) ====================

    private void enviarEmail(String to, String subject, String htmlContent) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);

        mailSender.send(message);
    }

    private String construirDireccion(AgendarCitas cita) {
        StringBuilder direccion = new StringBuilder(cita.getDireccion());
        if (cita.getCiudad() != null && !cita.getCiudad().isEmpty()) {
            direccion.append(", ").append(cita.getCiudad());
        }
        if (cita.getEstado() != null && !cita.getEstado().isEmpty()) {
            direccion.append(", ").append(cita.getEstado());
        }
        if (cita.getCodigoPostal() != null && !cita.getCodigoPostal().isEmpty()) {
            direccion.append(" ").append(cita.getCodigoPostal());
        }
        return direccion.toString();
    }

    private String buildModernEstimateEmailHtml(Estimate estimate) {
        String viewUrl = frontendUrl + "/view/estimate/" + estimate.getTrackingToken();
        String acceptUrl = frontendUrl + "/view/estimate/" + estimate.getTrackingToken() + "?action=accept";
        String rejectUrl = frontendUrl + "/view/estimate/" + estimate.getTrackingToken() + "?action=reject";
        String logoSrc = getLogoUrl();

        return String.format(
                """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <style>
                                body {
                                    margin: 0;
                                    padding: 0;
                                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
                                    background-color: #1a1a1a;
                                    color: #ffffff;
                                }
                                .email-container {
                                    max-width: 600px;
                                    margin: 0 auto;
                                    background-color: #1a1a1a;
                                }
                                .logo-section {
                                    text-align: center;
                                    padding: 40px 20px 30px;
                                }
                                .logo-box {
                                    display: inline-block;
                                    background-color: #ffffff;
                                    padding: 20px;
                                    border-radius: 8px;
                                }
                                .logo-text {
                                    font-size: 32px;
                                    font-weight: 700;
                                    color: #000000;
                                    margin: 0;
                                    letter-spacing: -0.5px;
                                }
                                .main-heading {
                                    text-align: center;
                                    font-size: 28px;
                                    font-weight: 600;
                                    margin: 30px 0 10px;
                                    color: #ffffff;
                                }
                                .balance-label {
                                    text-align: center;
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    margin: 10px 0 5px;
                                    text-transform: uppercase;
                                    letter-spacing: 1px;
                                }
                                .balance-amount {
                                    text-align: center;
                                    font-size: 48px;
                                    font-weight: 700;
                                    margin: 5px 0 30px;
                                    color: #ffffff;
                                }
                                .cta-buttons {
                                    text-align: center;
                                    margin: 30px 0;
                                    padding: 0 20px;
                                }
                                .cta-button {
                                    display: inline-block;
                                    background-color: #EE786B;
                                    color: #ffffff;
                                    text-decoration: none;
                                    padding: 16px 32px;
                                    border-radius: 8px;
                                    font-size: 16px;
                                    font-weight: 600;
                                    margin: 5px;
                                    transition: background-color 0.3s;
                                }
                                .cta-button:hover {
                                    background-color: #dc6a5e;
                                }
                                .estimate-details {
                                    background-color: #2a2a2a;
                                    margin: 30px 40px;
                                    padding: 25px;
                                    border-radius: 10px;
                                    border-left: 4px solid #EE786B;
                                }
                                .detail-row {
                                    display: flex;
                                    justify-content: space-between;
                                    padding: 10px 0;
                                    border-bottom: 1px solid #404040;
                                }
                                .detail-row:last-child {
                                    border-bottom: none;
                                }
                                .detail-label {
                                    color: #a0a0a0;
                                    font-size: 14px;
                                    font-weight: 500;
                                }
                                .detail-value {
                                    color: #ffffff;
                                    font-size: 14px;
                                    font-weight: 600;
                                }
                                .divider {
                                    height: 1px;
                                    background-color: #333333;
                                    margin: 30px 40px;
                                }
                                .message-section {
                                    padding: 0 40px;
                                    text-align: center;
                                    font-size: 15px;
                                    line-height: 1.6;
                                    color: #cccccc;
                                }
                                .footer-section {
                                    padding: 30px 40px;
                                    text-align: center;
                                }
                                .company-name {
                                    font-size: 16px;
                                    font-weight: 600;
                                    margin: 10px 0;
                                    color: #ffffff;
                                }
                                .company-details {
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    line-height: 1.8;
                                    margin: 5px 0;
                                }
                                .warning-box {
                                    background-color: #2a2a2a;
                                    border-left: 3px solid #EE786B;
                                    padding: 15px 20px;
                                    margin: 30px 40px;
                                    border-radius: 4px;
                                    font-size: 13px;
                                    color: #cccccc;
                                    line-height: 1.6;
                                }
                                @media only screen and (max-width: 600px) {
                                    .main-heading { font-size: 24px; }
                                    .balance-amount { font-size: 40px; }
                                    .message-section, .footer-section, .warning-box, .estimate-details {
                                        padding-left: 20px;
                                        padding-right: 20px;
                                        margin-left: 20px;
                                        margin-right: 20px;
                                    }
                                    .divider { margin-left: 20px; margin-right: 20px; }
                                    .cta-button {
                                        display: block;
                                        margin: 10px auto;
                                        max-width: 300px;
                                    }
                                }
                            </style>
                        </head>
                        <body>
                            <div class="email-container">
                                <!-- Logo Section -->
                                <div class="logo-section">
                                    <div class="logo-box">
                                       <img src="%s" alt="Company Logo" style="max-height: 55px; width: auto; display: block; margin: 0 auto;" />
                                    </div>
                                </div>

                                <!-- Main Content -->
                                <h2 class="main-heading">Your estimate is ready!</h2>

                                <p class="balance-label">ESTIMATE AMOUNT</p>
                                <p class="balance-amount">%s</p>

                                <!-- Estimate Details -->
                                <div class="estimate-details">
                                    <div class="detail-row">
                                        <span class="detail-label">Estimate Number</span>
                                        <span class="detail-value">#%s</span>
                                    </div>
                                    <div class="detail-row">
                                        <span class="detail-label">Issue Date</span>
                                        <span class="detail-value">%s</span>
                                    </div>
                                    <div class="detail-row">
                                        <span class="detail-label">Valid Until</span>
                                        <span class="detail-value">%s</span>
                                    </div>
                                    <div class="detail-row">
                                        <span class="detail-label">Customer</span>
                                        <span class="detail-value">%s</span>
                                    </div>
                                </div>

                                <!-- CTA Buttons -->
                                <div class="cta-buttons">
                                    <a href="%s" class="cta-button">View estimate</a>
                                    <a href="%s" class="cta-button">Accept</a>
                                    <a href="%s" class="cta-button">Reject</a>
                                </div>

                                <!-- Divider -->
                                <div class="divider"></div>

                                <!-- Message Section -->
                                <div class="message-section">
                                    <p>Thank you for considering our services. This estimate is valid until the expiry date shown above.
                                    Please review the details and let us know if you have any questions.</p>

                                    <p style="margin-top: 25px;"><strong>We look forward to working with you!</strong></p>
                                    <p style="margin-top: 5px;"><strong>Upholstery Co LLC</strong></p>
                                </div>

                                <!-- Footer -->
                                <div class="footer-section">
                                    <p class="company-name">Upholstery Co LLC</p>
                                    <p class="company-details">3517 Dora St</p>
                                    <p class="company-details">Fort Myers, FL 33916-5745</p>
                                    <p class="company-details" style="margin-top: 15px;">
                                        <a href="mailto:customerservice@example.com" style="color: #EE786B; text-decoration: none;">customerservice@example.com</a>
                                    </p>
                                    <p class="company-details">+1 (239) 271-9356</p>
                                    <p class="company-details">
                                        <a href="%s" style="color: #EE786B; text-decoration: none;">https://example.com/</a>
                                    </p>
                                </div>

                                <!-- Security Warning -->
                                <div class="warning-box">
                                    If you receive an email that seems fraudulent, please check with the business owner
                                    before taking action, or you can forward the email to
                                    <a href="mailto:security@intuit.com" style="color: #EE786B; text-decoration: none;">security@intuit.com</a>
                                    so we can look into it. Read more at
                                    <a href="https://security.intuit.com" style="color: #EE786B; text-decoration: none;">security.intuit.com</a>.
                                </div>
                            </div>
                        </body>
                        </html>
                        """,
                logoSrc,
                formatCurrency(estimate.getTotal()), // Estimate amount
                estimate.getEstimateNumber(),        // Estimate number
                estimate.getIssueDate(),             // Issue date
                estimate.getExpiryDate(),            // Expiry date
                estimate.getCustomer().getNameCustomer(), // Customer name
                viewUrl,
                acceptUrl,
                rejectUrl,
                frontendUrl
        );
    }

    private EmailTrackingResponse toEmailTrackingResponse(EmailTracking tracking) {
        return EmailTrackingResponse.builder()
                .id(tracking.getId())
                .trackingToken(tracking.getTrackingToken())
                .documentType(tracking.getDocumentType().name())
                .documentId(tracking.getDocumentId())
                .recipientEmail(tracking.getRecipientEmail())
                .subject(tracking.getSubject())
                .status(tracking.getStatus().name())
                .sentAt(tracking.getSentAt())
                .openedAt(tracking.getOpenedAt())
                .clickedAt(tracking.getClickedAt())
                .openCount(tracking.getOpenCount())
                .clickCount(tracking.getClickCount())
                .createdAt(tracking.getCreatedAt())
                .build();
    }

    @Transactional
    public void trackEmailClick(String trackingToken, String clickedUrl, String userAgent, String ipAddress) {
        emailTrackingRepository.findByTrackingToken(trackingToken).ifPresent(tracking -> {
            tracking.markAsClicked(clickedUrl, userAgent, ipAddress);
            emailTrackingRepository.save(tracking);

            log.info("✅ Email click tracked for token: {}, URL: {}", trackingToken, clickedUrl);
        });
    }

    public List<EmailTrackingResponse> getTrackingByDocument(DocumentTypeEnum documentType, Long documentId) {
        List<EmailTracking> trackings = emailTrackingRepository
                .findByDocumentTypeAndDocumentId(documentType, documentId);

        return trackings.stream()
                .map(this::toEmailTrackingResponse)
                .collect(Collectors.toList());
    }

    public Optional<EmailTrackingResponse> getLatestTrackingByDocument(DocumentTypeEnum documentType, Long documentId) {
        return emailTrackingRepository
                .findFirstByDocumentTypeAndDocumentIdOrderByCreatedAtDesc(documentType, documentId)
                .map(this::toEmailTrackingResponse);
    }

    public List<EmailTrackingResponse> getTrackingByEmail(String email) {
        List<EmailTracking> trackings = emailTrackingRepository.findByRecipientEmail(email);

        return trackings.stream()
                .map(this::toEmailTrackingResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public EmailTrackingResponse resendEstimate(Long estimateId, SendEmailRequest request) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new RuntimeException("Estimate not found"));

        String trackingToken = estimate.getTrackingToken();

        return sendEstimate(estimateId, request);
    }

    @Transactional
    public EmailTrackingResponse resendInvoice(Long invoiceId, SendEmailRequest request) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        return sendInvoice(invoiceId, request);
    }

    public Map<String, Object> getDocumentTrackingStats(DocumentTypeEnum documentType, Long documentId) {
        List<EmailTracking> trackings = emailTrackingRepository
                .findByDocumentTypeAndDocumentId(documentType, documentId);

        if (trackings.isEmpty()) {
            return Map.of(
                    "sent", false,
                    "totalSends", 0,
                    "opens", 0,
                    "clicks", 0);
        }

        int totalSends = trackings.size();
        long totalOpens = trackings.stream()
                .mapToInt(EmailTracking::getOpenCount)
                .sum();
        long totalClicks = trackings.stream()
                .mapToInt(EmailTracking::getClickCount)
                .sum();

        LocalDateTime lastSent = trackings.stream()
                .map(EmailTracking::getSentAt)
                .filter(java.util.Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        LocalDateTime lastOpened = trackings.stream()
                .map(EmailTracking::getOpenedAt)
                .filter(java.util.Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        return Map.of(
                "sent", true,
                "totalSends", totalSends,
                "opens", totalOpens,
                "clicks", totalClicks,
                "lastSent", lastSent != null ? lastSent : "",
                "lastOpened", lastOpened != null ? lastOpened : "");
    }

    /**
     * ✅ NUEVO MÉTODO 1: Notifica al cliente después de cada pago
     * - Si queda saldo: muestra balance due pendiente
     * - Si está pagado: muestra confirmación de pago completo
     */
    public void notificarPagoRecibido(Invoice invoice, Payment payment) {
        try {
            // Calcular porcentaje pagado
            BigDecimal percentage = invoice.getPaidAmount()
                    .divide(invoice.getTotal(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(invoice.getCustomer().getEmailCustomer());

            // ⭐ Subject diferente según el estado
            if (invoice.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
                helper.setSubject("✅ Invoice Paid - Thank you!");
            } else {
                helper.setSubject("Payment Received - Invoice #" + invoice.getInvoiceNumber());
            }

            String htmlContent = buildPaymentReceivedEmailHtml(invoice, payment, percentage);
            helper.setText(htmlContent, true);

            mailSender.send(message);

            log.info("✅ Email de pago recibido enviado a: {}", invoice.getCustomer().getEmailCustomer());

        } catch (MessagingException e) {
            log.error("❌ Error enviando email de pago recibido: {}", e.getMessage());
            throw new RuntimeException("Error enviando email: " + e.getMessage());
        }
    }

    /**
     * ✅ NUEVO MÉTODO 2: Template HTML para email de pago recibido
     */
    private String buildPaymentReceivedEmailHtml(Invoice invoice, Payment payment, BigDecimal percentage) {
        String viewPayUrl = frontendUrl + "/view/invoice/" + invoice.getTrackingToken();

        // ⭐ Detectar si está pagado completo o no
        boolean isPaidInFull = invoice.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0;

        String mainTitle = isPaidInFull ? "Payment Complete!" : "Payment Received";
        String balanceLabel = isPaidInFull ? "PAID IN FULL" : "BALANCE DUE";
        String balanceAmount = isPaidInFull ? "$0.00" : formatCurrency(invoice.getRemainingAmount());
        String buttonText = isPaidInFull ? "View invoice" : "View and pay remaining";
        String messageText = isPaidInFull
                ? "Thank you! Your invoice has been paid in full."
                : "Thank you for your payment. You can pay the remaining balance at any time.";

        String statusColor = isPaidInFull ? "#10b981" : "#f59e0b";
        String statusBadge = isPaidInFull
                ? String.format(
                        "<div style='background:%s;color:#fff;padding:12px 24px;border-radius:25px;display:inline-block;margin:20px 0;font-weight:700'>✅ PAID IN FULL</div>",
                        statusColor)
                : String.format(
                        "<div style='background:%s;color:#fff;padding:12px 24px;border-radius:25px;display:inline-block;margin:20px 0;font-weight:700'>⏳ PARTIALLY PAID</div>",
                        statusColor);

        String downloadPdfUrl = backendUrl + "/public/invoices/" + invoice.getTrackingToken() + "/download";
        String logoSrc = getLogoUrl();
        return String.format(
                """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <style>
                                body {
                                    margin: 0;
                                    padding: 0;
                                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
                                    background-color: #1a1a1a;
                                    color: #ffffff;
                                }
                                .email-container {
                                    max-width: 600px;
                                    margin: 0 auto;
                                    background-color: #1a1a1a;
                                }
                                .logo-section {
                                    text-align: center;
                                    padding: 40px 20px 30px;
                                }
                                .logo-box {
                                    display: inline-block;
                                    background-color: #ffffff;
                                    padding: 20px;
                                    border-radius: 8px;
                                }
                                .logo-text {
                                    font-size: 32px;
                                    font-weight: 700;
                                    color: #000000;
                                    margin: 0;
                                    letter-spacing: -0.5px;
                                }
                                .main-heading {
                                    text-align: center;
                                    font-size: 28px;
                                    font-weight: 600;
                                    margin: 30px 0 10px;
                                    color: #ffffff;
                                }
                                .balance-label {
                                    text-align: center;
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    margin: 10px 0 5px;
                                    text-transform: uppercase;
                                    letter-spacing: 1px;
                                }
                                .balance-amount {
                                    text-align: center;
                                    font-size: 48px;
                                    font-weight: 700;
                                    margin: 5px 0 30px;
                                    color: %s;
                                }
                                .payment-summary {
                                    background-color: #2a2a2a;
                                    margin: 30px 40px;
                                    padding: 25px;
                                    border-radius: 10px;
                                    border-left: 4px solid %s;
                                }
                                .summary-row {
                                    display: flex;
                                    justify-content: space-between;
                                    padding: 12px 0;
                                    border-bottom: 1px solid #404040;
                                }
                                .summary-row:last-child {
                                    border-bottom: none;
                                    padding-top: 15px;
                                    font-size: 18px;
                                    font-weight: 700;
                                }
                                .label {
                                    color: #a0a0a0;
                                    font-size: 14px;
                                }
                                .value {
                                    color: #ffffff;
                                    font-size: 14px;
                                    font-weight: 600;
                                }
                                .cta-button {
                                    text-align: center;
                                    margin: 30px 0;
                                }
                                .cta-button a {
                                    display: inline-block;
                                    background-color: #EE786B;
                                    color: #ffffff;
                                    text-decoration: none;
                                    padding: 16px 48px;
                                    border-radius: 8px;
                                    font-size: 16px;
                                    font-weight: 600;
                                    transition: background-color 0.3s;
                                }
                                .cta-button a:hover {
                                    background-color: #dc6a5e;
                                }
                                .payment-methods {
                                    text-align: center;
                                    padding: 20px;
                                    display: flex;
                                    justify-content: center;
                                    gap: 10px;
                                    flex-wrap: wrap;
                                }
                                .payment-icon {
                                    display: inline-block;
                                    border: 2px solid #404040;
                                    border-radius: 6px;
                                    padding: 8px 12px;
                                    background-color: transparent;
                                }
                                .divider {
                                    height: 1px;
                                    background-color: #333333;
                                    margin: 30px 40px;
                                }
                                .message-section {
                                    padding: 0 40px;
                                    text-align: center;
                                    font-size: 15px;
                                    line-height: 1.6;
                                    color: #cccccc;
                                }
                                .footer-section {
                                    padding: 30px 40px;
                                    text-align: center;
                                }
                                .company-name {
                                    font-size: 16px;
                                    font-weight: 600;
                                    margin: 10px 0;
                                    color: #ffffff;
                                }
                                .company-details {
                                    font-size: 14px;
                                    color: #a0a0a0;
                                    line-height: 1.8;
                                    margin: 5px 0;
                                }
                                .warning-box {
                                    background-color: #2a2a2a;
                                    border-left: 3px solid #EE786B;
                                    padding: 15px 20px;
                                    margin: 30px 40px;
                                    border-radius: 4px;
                                    font-size: 13px;
                                    color: #cccccc;
                                    line-height: 1.6;
                                }
                                @media only screen and (max-width: 600px) {
                                    .main-heading { font-size: 24px; }
                                    .balance-amount { font-size: 40px; }
                                    .message-section, .footer-section, .payment-summary {
                                        padding-left: 20px;
                                        padding-right: 20px;
                                        margin-left: 20px;
                                        margin-right: 20px;
                                    }
                                    .divider { margin-left: 20px; margin-right: 20px; }
                                }
                            </style>
                        </head>
                        <body>
                            <div class="email-container">
                                <!-- Logo Section -->
                                <div class="logo-section">
                                   <div class="logo-box">
                                              <img src="%s" alt="Company Logo" style="max-height: 55px; width: auto; display: block; margin: 0 auto;" />
                                          </div>
                                </div>

                                <!-- Main Content -->
                                <h2 class="main-heading">%s</h2>

                                <!-- Status Badge -->
                                <div style="text-align: center;">
                                    %s
                                </div>

                                <p class="balance-label">%s</p>
                                <p class="balance-amount">%s</p>

                                <!-- Payment Summary -->
                                <div class="payment-summary">
                                    <div class="summary-row">
                                        <span class="label">Invoice Total</span>
                                        <span class="value">%s</span>
                                    </div>
                                    <div class="summary-row">
                                        <span class="label">This Payment</span>
                                        <span class="value">%s</span>
                                    </div>
                                    <div class="summary-row">
                                        <span class="label">Total Paid (%s%%)</span>
                                        <span class="value">%s</span>
                                    </div>
                                    <div class="summary-row" style="color: %s;">
                                        <span class="label">Remaining Balance</span>
                                        <span class="value">%s</span>
                                    </div>
                                </div>

                                <!-- CTA Button -->
                                <div class="cta-button">
                                    <a href="%s" style="background-color: #EE786B; margin-right: 10px;">%s</a>
                                    <a href="%s" style="background-color: #404040;">Download PDF</a>
                                </div>

                                <!-- Payment Methods (solo si no está pagado completo) -->
                                %s

                                <!-- Divider -->
                                <div class="divider"></div>

                                <!-- Message Section -->
                                <div class="message-section">
                                    <p>%s</p>

                                    <p style="margin-top: 25px;"><strong>Thank you for your business!</strong></p>
                                    <p style="margin-top: 5px;"><strong>Upholstery Co LLC</strong></p>
                                </div>

                                <!-- Footer -->
                                <div class="footer-section">
                                    <p class="company-name">Upholstery Co LLC</p>
                                    <p class="company-details">3517 Dora St</p>
                                    <p class="company-details">Fort Myers, FL 33916-5745</p>
                                    <p class="company-details" style="margin-top: 15px;">
                                        <a href="mailto:customerservice@example.com" style="color: #EE786B; text-decoration: none;">customerservice@example.com</a>
                                    </p>
                                    <p class="company-details">+1 (239) 271-9356</p>
                                    <p class="company-details">
                                        <a href="%s" style="color: #EE786B; text-decoration: none;">https://example.com/</a>
                                    </p>
                                </div>

                                <!-- Security Warning -->
                                <div class="warning-box">
                                    If you receive an email that seems fraudulent, please check with the business owner
                                    before paying, or you can forward the email to
                                    <a href="mailto:security@intuit.com" style="color: #EE786B; text-decoration: none;">security@intuit.com</a>
                                    so we can look into it. Read more at
                                    <a href="https://security.intuit.com" style="color: #EE786B; text-decoration: none;">security.intuit.com</a>.
                                </div>
                            </div>
                        </body>
                        </html>
                                """,
                logoSrc,
                statusColor, // balance amount color
                statusColor, // payment summary border color
                mainTitle, // Payment Complete! o Payment Received
                statusBadge, // Badge de estado
                balanceLabel, // PAID IN FULL o BALANCE DUE
                balanceAmount, // $0.00 o el remaining amount
                formatCurrency(invoice.getTotal()), // Invoice Total
                formatCurrency(payment.getAmount()), // This Payment
                percentage.setScale(1, RoundingMode.HALF_UP), // Percentage
                formatCurrency(invoice.getPaidAmount()), // Total Paid
                statusColor, // Remaining balance color
                balanceAmount, // Remaining Balance
                viewPayUrl, // View button URL
                buttonText, // Button text
                downloadPdfUrl, // Download PDF button URL
                isPaidInFull ? "" : buildPaymentMethodsSectionForPaymentEmail(), // Payment methods
                messageText, // Message
                frontendUrl // Footer link
        );
    }

    /**
     * ✅ NUEVO MÉTODO 3: Sección de métodos de pago para email de pago recibido
     */
    private String buildPaymentMethodsSectionForPaymentEmail() {
        return """
                    <div class="payment-methods">
                        <span class="payment-icon" style="color: #1A1F71; font-weight: 700; font-size: 16px;">VISA</span>
                        <span class="payment-icon" style="color: #EB001B; font-weight: 700; font-size: 14px;">●●</span>
                        <span class="payment-icon" style="color: #FF6000; font-weight: 700; font-size: 12px;">DISCOVER</span>
                        <span class="payment-icon" style="color: #fff; font-weight: 600; font-size: 12px;">BANK</span>
                        <span class="payment-icon" style="color: #003087; font-weight: 700; font-size: 12px;">PayPal</span>
                        <span class="payment-icon" style="color: #00D4FF; font-weight: 700; font-size: 12px;">VENMO</span>
                    </div>
                """;
    }

}
