package com.fechup.Request;


import com.fechup.modelos.EstadoCita;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitaRequest {

    private String nombreCliente;
    private String emailCliente;
    private String telefonoCliente;
    private LocalDate fecha;           // Ej: 2025-11-18
    private LocalTime hora;            // Ej: 13:00:00
    private String servicioCita;
    private String mensaje;
    private String ciudad;

    private String direccion;
    private String estado;
    private String codigoPostal;
    private String direccionCompleta;
    private String referencia; // Referencia adicional (opcional)

    private String utmSource;
    private String utmMedium;
    private String utmCampaign;
    private String utmTerm;
    private String utmContent;



}
