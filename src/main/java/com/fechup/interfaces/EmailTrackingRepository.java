package com.fechup.interfaces;
import com.fechup.modelos.DocumentTypeEnum;
import com.fechup.modelos.EmailStatus;
import com.fechup.modelos.EmailTracking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.ZoneId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio para gestionar el seguimiento de correos electrónicos (EmailTracking)
 */
@Repository

public interface EmailTrackingRepository extends JpaRepository<EmailTracking, Long> {
    /**
     * Busca un tracking por su token único
     * El token se usa en las URLs de tracking (pixel y clicks)
     */
    Optional<EmailTracking> findByTrackingToken(String trackingToken);

    /**
     * Obtiene todos los trackings de un documento específico (Estimate o Invoice)
     * Ejemplo: Todos los correos enviados para la factura #123
     */
    List<EmailTracking> findByDocumentTypeAndDocumentId(DocumentTypeEnum documentType, Long documentId);

    /**
     * Obtiene todos los correos enviados a un email específico
     * Útil para ver el historial de correos de un cliente
     */
    List<EmailTracking> findByRecipientEmail(String email);

    /**
     * Obtiene todos los trackings por estado
     * Estados: PENDING, SENT, OPENED, CLICKED, BOUNCED, FAILED
     */
    List<EmailTracking> findByStatus(EmailStatus status);

    Optional<EmailTracking> findFirstByDocumentTypeAndDocumentIdOrderByCreatedAtDesc(
            DocumentTypeEnum documentType, Long documentId);

    /**
     * Obtiene el tracking más reciente de un documento
     * Útil para saber cuándo fue el último correo enviado
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.documentType = :type AND et.documentId = :id " +
            "ORDER BY et.createdAt DESC")
    List<EmailTracking> findLatestByDocument(@Param("type") DocumentTypeEnum type,
                                             @Param("id") Long id);

    /**
     * Obtiene correos enviados en un rango de fechas
     * Útil para reportes de actividad de correos
     */
    List<EmailTracking> findBySentAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Encuentra correos que han sido abiertos
     * Útil para medir engagement
     */
    List<EmailTracking> findByOpenedAtIsNotNull();

    /**
     * Encuentra correos que NO han sido abiertos después de X días
     * Útil para enviar recordatorios automáticos
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.status = 'SENT' " +
            "AND et.openedAt IS NULL " +
            "AND et.sentAt < :cutoffDate")
    List<EmailTracking> findUnopened(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Calcula tasa de apertura por tipo de documento
     * Retorna: [DocumentType, total_enviados, total_abiertos]
     */
    @Query("SELECT et.documentType, " +
            "COUNT(et) as total, " +
            "SUM(CASE WHEN et.openedAt IS NOT NULL THEN 1 ELSE 0 END) as opened " +
            "FROM EmailTracking et " +
            "WHERE et.status IN ('SENT', 'OPENED', 'CLICKED') " +
            "GROUP BY et.documentType")
    List<Object[]> getOpenRateByDocumentType();

    /**
     * Cuenta cuántos correos se han enviado para un documento
     */
    long countByDocumentTypeAndDocumentId(DocumentTypeEnum documentType, Long documentId);

    /**
     * Obtiene trackings con múltiples aperturas (más de X veces)
     * Útil para identificar clientes muy interesados
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.openCount > :minCount " +
            "ORDER BY et.openCount DESC")
    List<EmailTracking> findHighEngagement(@Param("minCount") Integer minCount);

    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.sentAt >= :start AND et.sentAt < :end " +
            "ORDER BY et.sentAt DESC")
    List<EmailTracking> findSentBetween(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    default List<EmailTracking> findSentToday() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Bogota"));
        return findSentBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.openedAt >= :start AND et.openedAt < :end " +
            "ORDER BY et.openedAt DESC")
    List<EmailTracking> findOpenedBetween(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);

    default List<EmailTracking> findOpenedToday() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Bogota"));
        return findOpenedBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    /**
     * Encuentra correos que fueron enviados pero nunca vistos
     * Ordenados por fecha (más antiguos primero)
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.status = 'SENT' " +
            "AND et.openedAt IS NULL " +
            "AND et.sentAt IS NOT NULL " +
            "ORDER BY et.sentAt ASC")
    List<EmailTracking> findNeverOpened();

    /**
     * Obtiene estadísticas de correos por cliente
     * Retorna: [recipientEmail, total_enviados, total_abiertos, total_clicks]
     */
    @Query("SELECT et.recipientEmail, " +
            "COUNT(et) as total, " +
            "SUM(CASE WHEN et.openedAt IS NOT NULL THEN 1 ELSE 0 END) as opened, " +
            "SUM(CASE WHEN et.clickedAt IS NOT NULL THEN 1 ELSE 0 END) as clicked " +
            "FROM EmailTracking et " +
            "GROUP BY et.recipientEmail " +
            "ORDER BY total DESC")
    List<Object[]> getEmailStatsByRecipient();

    /**
     * Encuentra correos enviados a un documento específico en las últimas 24 horas
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.documentType = :type " +
            "AND et.documentId = :id " +
            "AND et.sentAt >= :since " +
            "ORDER BY et.sentAt DESC")
    List<EmailTracking> findRecentByDocument(@Param("type") DocumentTypeEnum type,
                                             @Param("id") Long id,
                                             @Param("since") LocalDateTime since);

    /**
     * Cuenta correos fallidos por tipo de documento
     */
    @Query("SELECT et.documentType, COUNT(et) " +
            "FROM EmailTracking et " +
            "WHERE et.status IN ('FAILED', 'BOUNCED') " +
            "GROUP BY et.documentType")
    List<Object[]> countFailedByDocumentType();

    /**
     * Obtiene el promedio de aperturas por correo enviado
     */
    @Query("SELECT AVG(et.openCount) FROM EmailTracking et WHERE et.openedAt IS NOT NULL")
    Double getAverageOpenCount();

    /**
     * Obtiene correos con clicks pero sin aperturas registradas
     * (puede pasar si el pixel no carga pero hacen click en links)
     */
    @Query("SELECT et FROM EmailTracking et " +
            "WHERE et.clickedAt IS NOT NULL " +
            "AND et.openedAt IS NULL")
    List<EmailTracking> findClickedButNotOpened();


}
