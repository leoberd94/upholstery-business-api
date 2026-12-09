package com.fechup.response;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DisponibilidadResponse {

    private LocalDate fecha;
    private boolean disponible;
    private int citasOcupadas;  // 0, 1 o 2
    private int citasDisponibles; // 2, 1 o 0
    private String mensaje;
}
