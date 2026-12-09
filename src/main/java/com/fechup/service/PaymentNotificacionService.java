package com.fechup.service;

import com.fechup.modelos.Invoice;
import com.fechup.modelos.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import jakarta.mail.internet.MimeMessage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * ✅ SERVICIO DE NOTIFICACIONES DE PAGO
 * Se integra perfectamente con tu EmailService existente
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentNotificacionService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${notification.email:${spring.mail.username}}")
    private String adminEmail;

    @Value("${app.frontend-url:https://example.com}")
    private String frontendUrl;

    /**
     * ✅ Email al cliente confirmando su pago
     */
    public void sendPaymentConfirmationToClient(Payment payment, Invoice invoice) {
        try {
            log.info("📧 Enviando confirmación de pago al cliente: {}", invoice.getCustomer().getEmailCustomer());

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(invoice.getCustomer().getEmailCustomer());
            helper.setSubject("✅ Pago Recibido - Factura #" + invoice.getInvoiceNumber());
            helper.setText(buildClientEmail(payment, invoice), true);

            mailSender.send(message);
            log.info("✅ Email enviado exitosamente");

        } catch (Exception e) {
            log.error("❌ Error enviando email: {}", e.getMessage(), e);
        }
    }

    /**
     * ✅ Email al admin notificando el pago
     */
    public void sendPaymentNotificationToAdmin(Payment payment, Invoice invoice) {
        try {
            log.info("📧 Enviando notificación al admin");

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(adminEmail);
            helper.setSubject("💰 Nuevo Pago - " + invoice.getInvoiceNumber());
            helper.setText(buildAdminEmail(payment, invoice), true);

            mailSender.send(message);
            log.info("✅ Notificación admin enviada");

        } catch (Exception e) {
            log.error("❌ Error: {}", e.getMessage(), e);
        }
    }

    /**
     * ✅ HTML para email del cliente
     */
    private String buildClientEmail(Payment payment, Invoice invoice) {
        BigDecimal percentage = calculatePercentage(payment.getAmount(), invoice.getTotal());
        boolean isPaid = invoice.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0;

        String color = isPaid ? "#10b981" : "#f59e0b";
        String status = isPaid ? "PAGADO COMPLETO" : "PAGO PARCIAL";
        String icon = isPaid ? "🎉" : "💰";

        return String.format("""
<!DOCTYPE html>
<html><head><meta charset="UTF-8"><style>
body{font-family:Arial,sans-serif;margin:0;padding:0;background:#f3f4f6}
.container{max-width:650px;margin:40px auto;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 6px rgba(0,0,0,0.1)}
.header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:40px 30px;text-align:center}
.header h1{margin:0 0 10px 0;font-size:28px}
.badge{background:%s;color:#fff;padding:12px 20px;border-radius:25px;display:inline-block;margin:20px 0;font-size:14px;font-weight:700}
.content{padding:40px 30px}
.details{background:#f9fafb;border-radius:8px;padding:20px;margin:20px 0}
.row{display:flex;justify-content:space-between;padding:10px 0;border-bottom:1px solid #e5e7eb}
.row:last-child{border-bottom:none}
.label{color:#6b7280;font-size:14px}
.value{color:#111827;font-size:16px;font-weight:600}
.amounts{border:2px solid #e5e7eb;border-radius:8px;padding:20px;margin:20px 0}
.amount-row{display:flex;justify-content:space-between;padding:8px 0}
.paid{color:#10b981;font-size:20px;font-weight:700}
.remaining{color:%s;font-size:20px;font-weight:700}
.info{background:%s;border-left:4px solid %s;border-radius:8px;padding:20px;margin:20px 0}
.info h3{margin:0 0 10px 0;color:%s;font-size:16px}
.button{display:inline-block;background:linear-gradient(135deg,#3b82f6,#2563eb);color:#fff;padding:16px 32px;text-decoration:none;border-radius:8px;font-weight:600}
.footer{background:#f9fafb;padding:30px;text-align:center;border-top:1px solid #e5e7eb;color:#6b7280;font-size:14px}
</style></head><body>
<div class="container">
<div class="header"><h1>%s Pago Recibido</h1><p>Gracias por tu pago</p></div>
<div class="content">
<div style="text-align:center"><div class="badge">%s %s</div></div>
<p>Hola <strong>%s</strong>,</p>
<p>Hemos recibido tu pago correctamente:</p>
<div class="details">
<div class="row"><span class="label">Factura:</span><span class="value">#%s</span></div>
<div class="row"><span class="label">Fecha:</span><span class="value">%s</span></div>
<div class="row"><span class="label">Método:</span><span class="value">%s</span></div>
<div class="row"><span class="label">ID:</span><span class="value">%s</span></div>
</div>
<div class="amounts">
<div class="amount-row"><span class="label">Total factura:</span><span class="value">%s</span></div>
<div style="border-top:1px solid #e5e7eb;margin:12px 0"></div>
<div class="amount-row"><span class="label">💰 Pagado (%s%%):</span><span class="paid">%s</span></div>
<div style="border-top:2px solid %s;margin:12px 0"></div>
<div class="amount-row"><span class="label">%s Pendiente:</span><span class="remaining">%s</span></div>
</div>
%s
<div style="text-align:center;margin:30px 0">
<a href="%s/view/invoice/%s" class="button">📄 Ver Factura</a>
</div>
</div>
<div class="footer">
<p><strong>Upholstery Co</strong></p>
<p style="font-size:12px;margin-top:10px">Correo automático - No responder</p>
</div>
</div>
</body></html>
                """,
                color, // badge color
                isPaid ? "#10b981" : "#ef4444", // remaining color
                isPaid ? "#d1fae5" : "#fef3c7", // info bg
                isPaid ? "#10b981" : "#f59e0b", // info border
                isPaid ? "#065f46" : "#92400e", // info text
                icon, // header icon
                icon, status, // badge
                invoice.getCustomer().getNameCustomer(),
                invoice.getInvoiceNumber(),
                payment.getPaymentDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                getPaymentMethod(payment),
                payment.getTransactionId() != null ? payment.getTransactionId() : "N/A",
                formatMoney(invoice.getTotal()),
                percentage.setScale(1, RoundingMode.HALF_UP),
                formatMoney(payment.getAmount()),
                isPaid ? "#10b981" : "#f59e0b",
                isPaid ? "✅" : "⚠️",
                formatMoney(invoice.getRemainingAmount()),
                getInfoBox(isPaid, invoice.getRemainingAmount()),
                frontendUrl, invoice.getTrackingToken()
        );
    }

    /**
     * ✅ HTML para email del admin
     */
    private String buildAdminEmail(Payment payment, Invoice invoice) {
        BigDecimal pct = calculatePercentage(payment.getAmount(), invoice.getTotal());

        return String.format("""
<!DOCTYPE html>
<html><head><meta charset="UTF-8"><style>
body{font-family:Arial,sans-serif;margin:0;padding:0}
.container{max-width:600px;margin:20px auto;padding:20px}
.header{background:linear-gradient(135deg,#1f2937,#111827);color:#fff;padding:30px;text-align:center;border-radius:10px 10px 0 0}
.content{background:#f9f9f9;padding:30px;border-radius:0 0 10px 10px}
.row{background:#fff;padding:15px;margin:10px 0;border-radius:5px;border-left:4px solid #3b82f6}
.label{font-weight:bold;color:#3b82f6}
</style></head><body>
<div class="container">
<div class="header"><h1>💰 Nuevo Pago Recibido</h1></div>
<div class="content">
<h2>Detalles</h2>
<div class="row"><span class="label">Cliente:</span> %s</div>
<div class="row"><span class="label">Email:</span> %s</div>
<div class="row"><span class="label">Factura:</span> #%s</div>
<div class="row"><span class="label">Pagado:</span> <strong style="color:#10b981;font-size:18px">%s (%s%%)</strong></div>
<div class="row"><span class="label">Pendiente:</span> <strong style="color:#ef4444;font-size:16px">%s</strong></div>
<div class="row"><span class="label">Método:</span> %s</div>
<div class="row"><span class="label">ID:</span> %s</div>
</div>
</div>
</body></html>
                """,
                invoice.getCustomer().getNameCustomer(),
                invoice.getCustomer().getEmailCustomer(),
                invoice.getInvoiceNumber(),
                formatMoney(payment.getAmount()),
                pct.setScale(1, RoundingMode.HALF_UP),
                formatMoney(invoice.getRemainingAmount()),
                getPaymentMethod(payment),
                payment.getTransactionId() != null ? payment.getTransactionId() : "N/A"
        );
    }

    // ==================== AUXILIARES ====================

    private BigDecimal calculatePercentage(BigDecimal amount, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return amount.divide(total, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
    }

    private String formatMoney(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(Locale.US).format(amount);
    }

    private String getPaymentMethod(Payment payment) {
        if (payment.getCardBrand() != null && payment.getLast4() != null) {
            return payment.getCardBrand() + " •••• " + payment.getLast4();
        }
        return payment.getPaymentMethod().toString();
    }

    private String getInfoBox(boolean isPaid, BigDecimal remaining) {
        if (isPaid) {
            return "<div class=\"info\"><h3>🎉 ¡Factura Pagada!</h3><p>Pagado en su totalidad. Gracias.</p></div>";
        }
        return String.format(
                "<div class=\"info\"><h3>ℹ️ Saldo Pendiente</h3><p>Queda <strong>%s</strong> por pagar.</p></div>",
                formatMoney(remaining)
        );
    }
}