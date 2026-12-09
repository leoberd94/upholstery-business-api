package com.fechup.interfaces;

import com.fechup.modelos.contacts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ContactRepository extends JpaRepository<contacts, Long> {


    // Buscar por estado
    List<contacts> findByStatus(String status);

    // Buscar por email
    List<contacts> findByEmail(String email);

    // Ordenar por fecha de creación descendente
    List<contacts> findAllByOrderByCreatedAtDesc();

    // ========== MÉTODOS UTM CORREGIDOS ==========

    /**
     * Contar contactos por fuente UTM
     * Retorna: [["google", 45], ["facebook", 30], ["direct", 12]]
     */
    @Query("SELECT c.utmSource, COUNT(c) FROM contacts c " +
            "WHERE c.utmSource IS NOT NULL " +
            "GROUP BY c.utmSource " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> countByUtmSource();

    /**
     * Contar contactos por campaña
     * Retorna: [["summer_sale", 25], ["black_friday", 18]]
     */
    @Query("SELECT c.utmCampaing, COUNT(c) FROM contacts c " +
            "WHERE c.utmCampaing IS NOT NULL " +
            "GROUP BY c.utmCampaing " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> countByCampaign();

    /**
     * Contar contactos por medio (cpc, organic, email, etc.)
     */
    @Query("SELECT c.utmMedium, COUNT(c) FROM contacts c " +
            "WHERE c.utmMedium IS NOT NULL " +
            "GROUP BY c.utmMedium " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> countByUtmMedium();

    /**
     * Obtener contactos de una campaña específica
     */
    List<contacts> findByUtmCampaing(String utmCampaing);

    /**
     * Obtener contactos de una fuente específica
     */
    List<contacts> findByUtmSource(String utmSource);

    /**
     * Estadísticas UTM en un rango de fechas
     */
    @Query("SELECT c.utmSource, c.utmMedium, c.utmCampaing, COUNT(c) " +
            "FROM contacts c " +
            "WHERE c.createdAt BETWEEN :startDate AND :endDate " +
            "AND c.utmSource IS NOT NULL " +
            "GROUP BY c.utmSource, c.utmMedium, c.utmCampaing " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> getUtmStatsByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Contactos sin UTM (tráfico directo)
     */
    @Query("SELECT COUNT(c) FROM contacts c " +
            "WHERE c.utmSource IS NULL OR c.utmSource = ''")
    Long countDirectTraffic();
}
