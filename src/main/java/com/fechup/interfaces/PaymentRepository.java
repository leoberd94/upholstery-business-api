package com.fechup.interfaces;

import com.fechup.modelos.Payment;
import com.fechup.modelos.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {


    // Buscar pagos por invoice
    List<Payment> findByInvoiceId(Long invoiceId);

    // Buscar pagos por invoice ordenados por fecha
    List<Payment> findByInvoiceIdOrderByPaymentDateDesc(Long invoiceId);

    // Buscar por transaction ID de Square
    Optional<Payment> findByTransactionId(String transactionId);

    // Buscar por status
    List<Payment> findByStatus(PaymentStatus status);

    // Buscar pagos completados de una invoice
    List<Payment> findByInvoiceIdAndStatus(Long invoiceId, PaymentStatus status);

    // Buscar pagos en un rango de fechas
    List<Payment> findByPaymentDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Suma total pagado para una invoice
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.invoice.id = :invoiceId AND p.status = 'COMPLETED'")
    BigDecimal sumPaidAmountByInvoiceId(@Param("invoiceId") Long invoiceId);

    // Contar pagos de una invoice
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.invoice.id = :invoiceId")
    Integer countPaymentsByInvoiceId(@Param("invoiceId") Long invoiceId);

    // Último pago de una invoice
    Optional<Payment> findFirstByInvoiceIdAndStatusOrderByPaymentDateDesc(Long invoiceId, PaymentStatus status);

    // Verificar si existe un pago con ese transactionId
    boolean existsByTransactionId(String transactionId);
    Optional<Payment> findByOrderId(String orderId);

    boolean existsByOrderId(String orderId);



}
