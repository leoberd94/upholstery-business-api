package com.fechup.interfaces;

import com.fechup.modelos.AgendarCitas;
import com.fechup.modelos.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
@Repository
public interface RepositoryCitas extends JpaRepository<AgendarCitas, Long > {




        @Query("SELECT COUNT(c) FROM AgendarCitas c WHERE c.fecha = :fecha And c.estadoCita != 'CANCELADA'")
        long contarCitasPorDia(@Param("fecha") LocalDate fecha);

        boolean existsByFechaAndHoraAndEstadoCitaNot(LocalDate fecha, LocalTime hora, EstadoCita estadoCita);

        // ✅ CORREGIDO: Cambiar "Estado" por "EstadoCita"
        List<AgendarCitas> findByFechaAndEstadoCitaNotOrderByHora(LocalDate fecha, EstadoCita estadoCita);

        @Query("SELECT c FROM AgendarCitas c WHERE c.fecha BETWEEN :inicio AND :fin AND c.estadoCita != 'CANCELADA' ORDER BY c.fecha, c.hora")
        List<AgendarCitas> obtenerCitasEnRango(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

        // ✅ CORREGIDO: Cambiar "Estado" por "EstadoCita"
        List<AgendarCitas> findByEstadoCitaNotOrderByFechaDescHoraDesc(EstadoCita estadoCita);

        List<AgendarCitas> findByEmailClienteOrderByFechaDescHoraDesc(String emailCliente);

        List<AgendarCitas> findByCiudad(String ciudad);

        // Este SÍ es correcto porque "estado" es el campo geográfico (String)
        List<AgendarCitas> findByEstado(String estado);

        List<AgendarCitas> findByCodigoPostal(String codigoPostal);

        List<AgendarCitas> findByDireccionCompletaContaining(String fragmento);

        List<AgendarCitas> findByEstadoCita(EstadoCita estadoCita);

    // ========== MÉTODOS UTM ==========

    @Query("SELECT c.utmSource, COUNT(c) FROM AgendarCitas c " +
            "WHERE c.utmSource IS NOT NULL " +
            "GROUP BY c.utmSource " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> countByUtmSource();

    @Query("SELECT c.utmCampaing, COUNT(c) FROM AgendarCitas c " +
            "WHERE c.utmCampaing IS NOT NULL " +
            "GROUP BY c.utmCampaing " +
            "ORDER BY COUNT(c) DESC")
    List<Object[]> countByCampaing();

    @Query("SELECT c.utmSource, c.estadoCita, COUNT(c) " +
            "FROM AgendarCitas c " +
            "WHERE c.utmSource IS NOT NULL " +
            "GROUP BY c.utmSource, c.estadoCita")
    List<Object[]> countBySourceAndStatus();

    // ✅ CORREGIDO: c.utmCampaing (sin 'p')
    @Query("SELECT COUNT(c) FROM AgendarCitas c " +
            "WHERE c.utmCampaing = :campaing " +
            "AND c.estadoCita = 'CONFIRMADA'")
    Long countConfirmedByCampaing(@Param("campaing") String campaign);

    List<AgendarCitas> findByUtmCampaing(String utmCampaing);

    List<AgendarCitas> findByUtmSource(String utmSource);
    }

