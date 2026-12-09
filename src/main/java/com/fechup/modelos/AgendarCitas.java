package com.fechup.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;


@Entity
@Table(name = "citas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgendarCitas {


    // Datos cliente
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombreCliente;

    @Column(nullable = false)
    private String emailCliente;

    @Column(nullable = false)
    private String telefonoCliente;

    // ============================================
    // DIRECCIÓN DE DELIVERY (NUEVO)
    // ============================================

    @Column(nullable = false)
    private String direccion; // Ej: "123 Main Street"

    @Column(nullable = false)
    private String ciudad; // Ej: "Miami"

    @Column(nullable = false)
    private String estado ; // Ej: "FL" o "Florida"

    @Column(nullable = false, length = 10)
    private String codigoPostal; // Ej: "33101"

    @Column(length = 200)
    private String direccionCompleta; // Dirección formateada completa (opcional)

    @Column(length = 100)
    private String referencia; // Referencia adicional (opcional)

    // ============================================
    // Datos cita
    // ============================================

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "hora", nullable = false)
    private LocalTime hora;

    @Column(nullable = false)
    private String servicioCita;

    @Column(length = 500)
    private String mensaje;

    @Column(nullable = true)  // o simplemente quita "nullable = false"
    private String utmSource;

    @Column(nullable = true)
    private String utmMedium;

    @Column(nullable = true)
    private String utmCampaing;

    @Column(nullable = true)
    private String utmTerm;

    @Column(nullable = true)
    private String utmContent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCita estadoCita;

    // ID del evento Google Calendar
    @Column(name = "google_event_id")
    private String googleEventId;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    @PrePersist
    protected void onCreate() {
        fechaCreacion = LocalDateTime.now();
        if (estadoCita == null) {
            estadoCita = EstadoCita.PENDIENTE;
        }
        // Generar dirección completa automáticamente
        if (direccionCompleta == null || direccionCompleta.isEmpty()) {
            direccionCompleta = String.format("%s, %s, %s %s",
                    direccion, ciudad, estado, codigoPostal);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        // Actualizar dirección completa si cambian los campos
        direccionCompleta = String.format("%s, %s, %s %s",
                direccion, ciudad, estado, codigoPostal);
    }

}
