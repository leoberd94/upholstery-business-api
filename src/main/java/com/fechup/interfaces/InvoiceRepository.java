package com.fechup.interfaces;
import com.fechup.modelos.Invoice;
import com.fechup.modelos.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;


@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long>{
    /**
     * Busca una factura por su número único
     * Ejemplo: "INV-2024-0001"
     */
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    /**
     * Busca una factura por su token de tracking
     * Usado para URLs públicas sin autenticación
     */
    Optional<Invoice> findByTrackingToken(String trackingToken);


    Optional<Invoice> findByPublicPaymentToken(String publicPaymentToken);


    /**
     * Obtiene todas las facturas de un cliente específico
     */
    List<Invoice> findByCustomerId(Long customerId);

    /**
     * Obtiene facturas por estado
     * Estados: DRAFT, SENT, VIEWED, PARTIALLY_PAID, PAID, OVERDUE, CANCELLED
     */
    List<Invoice> findByStatus(InvoiceStatus status);

    /**
     * Obtiene todas las facturas creadas desde un estimado específico
     */
    List<Invoice> findBySourceEstimateId(Long estimateId);

    /**
     * Encuentra facturas vencidas que aún no han sido pagadas completamente
     * Usado por tarea programada para actualizar estados automáticamente
     */
    @Query("SELECT i FROM Invoice i WHERE i.status IN ('SENT', 'VIEWED', 'PARTIALLY_PAID') AND i.dueDate < :date")
    List<Invoice> findOverdueInvoices(@Param("date") LocalDate date);

    /**
     * Obtiene el último número de factura para generar el siguiente
     * Ejemplo: si existe "INV-2024-0015", retorna ese para generar "INV-2024-0016"
     */
    @Query("SELECT MAX(i.invoiceNumber) FROM Invoice i WHERE i.invoiceNumber LIKE :prefix%")
    String findLastInvoiceNumber(@Param("prefix") String prefix);

    /**
     * Busca facturas emitidas en un rango de fechas
     */
    List<Invoice> findByIssueDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Busca facturas que vencen en un rango de fechas
     */
    List<Invoice> findByDueDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Encuentra facturas que vencen pronto (próximos X días)
     * Útil para enviar recordatorios automáticos
     */
    @Query("SELECT i FROM Invoice i WHERE i.status IN ('SENT', 'VIEWED', 'PARTIALLY_PAID') " +
            "AND i.dueDate BETWEEN :today AND :futureDate")
    List<Invoice> findDueSoon(@Param("today") LocalDate today,
                              @Param("futureDate") LocalDate futureDate);

    /**
     * Cuenta cuántas facturas hay en cada estado
     * Útil para dashboard y reportes
     */
    long countByStatus(InvoiceStatus status);

    /**
     * Suma el total de dinero cobrado en un rango de fechas
     * Útil para reportes de ingresos
     */
    @Query("SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i " +
            "WHERE i.status = 'PAID' AND i.paidAt BETWEEN :startDate AND :endDate")
    BigDecimal sumPaidAmountByDateRange(@Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate);

    /**
     * Suma el total de dinero pendiente de cobro
     * Útil para ver cuentas por cobrar
     */
    @Query("SELECT COALESCE(SUM(i.remainingAmount), 0) FROM Invoice i " +
            "WHERE i.status IN ('SENT', 'VIEWED', 'PARTIALLY_PAID', 'OVERDUE')")
    BigDecimal sumOutstandingAmount();

    /**
     * Obtiene todas las facturas ordenadas por fecha de creación (más recientes primero)
     */
    List<Invoice> findAllByOrderByCreatedAtDesc();

    /**
     * Obtiene facturas de un cliente ordenadas por fecha de vencimiento
     * Útil para priorizar cuáles cobrar primero
     */
    List<Invoice> findByCustomerIdOrderByDueDateAsc(Long customerId);

    /**
     * Verifica si existe una factura con un número específico
     */
    boolean existsByInvoiceNumber(String invoiceNumber);

    /**
     * Cuenta cuántas facturas tiene un cliente
     */
    long countByCustomerId(Long customerId);

    /**
     * Obtiene las últimas N facturas
     */
    List<Invoice> findTop10ByOrderByCreatedAtDesc();

    boolean existsBySourceEstimateId(Long estimateId);

    Optional<Invoice> findByPendingOrderId(String pendingOrderId);
}


