package com.fechup.interfaces;


import com.fechup.modelos.EstimateStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.fechup.modelos.Estimate;



@Repository
public interface EstimateRepository extends JpaRepository<Estimate, Long> {
    /**
     * Busca un estimado por su número único
     */
    Optional<Estimate> findByEstimateNumber(String estimateNumber);

    /**
     * Busca un estimado por su token de tracking (para URLs públicas)
     */
    Optional<Estimate> findByTrackingToken(String trackingToken);

    /**
     * Obtiene todos los estimados de un cliente
     */
    List<Estimate> findByCustomerId(Long customerId);

    /**
     * Obtiene estimados por estado
     */
    List<Estimate> findByStatus(EstimateStatus status);

    /**
     * Encuentra estimados expirados que aún no han sido marcados como tal
     */
    @Query("SELECT e FROM Estimate e WHERE e.status = :status AND e.expiryDate < :date")
    List<Estimate> findExpiredEstimates(@Param("status") EstimateStatus status, @Param("date") LocalDate date);

    /**
     * Obtiene el último número de estimado con un prefijo dado (para generar el siguiente)
     */
    @Query("SELECT MAX(e.estimateNumber) FROM Estimate e WHERE e.estimateNumber LIKE :prefix%")
    String findLastEstimateNumber(@Param("prefix") String prefix);

    /**
     * Busca estimados por rango de fechas
     */
    List<Estimate> findByIssueDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Obtiene estimados próximos a expirar (en los próximos X días)
     */
    @Query("SELECT e FROM Estimate e WHERE e.status IN ('SENT', 'VIEWED') AND e.expiryDate BETWEEN :today AND :futureDate")
    List<Estimate> findExpiringSoon(@Param("today") LocalDate today, @Param("futureDate") LocalDate futureDate);

    /**
     * Cuenta estimados por estado
     */
    long countByStatus(EstimateStatus status);

    /**
     * Obtiene estimados ordenados por fecha de creación (más recientes primero)
     */
    List<Estimate> findAllByOrderByCreatedAtDesc();
}

