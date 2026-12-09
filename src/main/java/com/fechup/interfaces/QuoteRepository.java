package com.fechup.interfaces;

import com.fechup.modelos.FormularioCotizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuoteRepository extends JpaRepository<FormularioCotizacion, Long> {
        List<FormularioCotizacion> findByStatus(String status);

        List<FormularioCotizacion> findByEmail(String email);
        // ========== MÉTODOS UTM CORREGIDOS ==========

        @Query("SELECT q.utmSource, COUNT(q) FROM FormularioCotizacion q " +
                        "WHERE q.utmSource IS NOT NULL " +
                        "GROUP BY q.utmSource " +
                        "ORDER BY COUNT(q) DESC")
        List<Object[]> countByUtmSource();

        @Query("SELECT q.utmCampaing, COUNT(q) FROM FormularioCotizacion q " +
                        "WHERE q.utmCampaing IS NOT NULL " +
                        "GROUP BY q.utmCampaing " +
                        "ORDER BY COUNT(q) DESC")
        List<Object[]> countByCampaign();

        /**
         * Cotizaciones por fuente y estado
         * Útil para calcular tasa de conversión por canal
         */
        @Query("SELECT q.utmSource, q.status, COUNT(q) " +
                        "FROM FormularioCotizacion q " +
                        "WHERE q.utmSource IS NOT NULL " +
                        "GROUP BY q.utmSource, q.status")
        List<Object[]> countBySourceAndStatus();

        List<FormularioCotizacion> findByUtmCampaing(String utmCampaing);

        List<FormularioCotizacion> findByUtmSource(String utmSource);

        /**
         * Obtiene todas las cotizaciones ordenadas por fecha de creación (más recientes
         * primero)
         */
        List<FormularioCotizacion> findAllByOrderByCreatedAtDesc();
}
