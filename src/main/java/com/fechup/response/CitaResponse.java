package com.fechup.response;


import com.fechup.modelos.EstadoCita;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitaResponse {
    private Long id;
    private String nombreCliente;
    private String emailCliente;
    private String telefonoCliente;
    private LocalDate fecha;
    private LocalTime hora;
    private String servicio;
    private String notas;
    private EstadoCita estadoCita;
    private String googleEventId;
    private LocalDateTime fechaCreacion;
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
