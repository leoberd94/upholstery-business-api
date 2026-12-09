package com.fechup.controller;

import com.fechup.Request.CitaRequest;
import com.fechup.response.CitaResponse;
import com.fechup.response.DisponibilidadResponse;
import com.fechup.service.CitaServices;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/citas")
@RequiredArgsConstructor

public class CitasController {

    private final CitaServices citaService;

    // ==================== CREATE ====================

    /**
     * Crear nueva cita
     * POST http://localhost:8080/api/citas
     * Body: CitaRequest JSON
     */
    @PostMapping
    public ResponseEntity<?> crearCita(@RequestBody CitaRequest request) {
        try {
            CitaResponse cita = citaService.crearCita(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(cita);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(crearMensajeError(e.getMessage()));
        }
    }

    // ==================== READ ====================

    /**
     * Obtener todas las citas activas
     * GET http://localhost:8080/api/citas
     */
    @GetMapping
    public ResponseEntity<List<CitaResponse>> obtenerTodasActivas() {
        return ResponseEntity.ok(citaService.obtenerTodasActivas());
    }

    /**
     * Obtener cita por ID
     * GET http://localhost:8080/api/citas/1
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {
        try {
            CitaResponse cita = citaService.obtenerPorId(id);
            return ResponseEntity.ok(cita);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(crearMensajeError(e.getMessage()));
        }
    }

    /**
     * Obtener citas de un día específico
     * GET http://localhost:8080/api/citas/dia/2025-11-18
     */
    @GetMapping("/dia/{fecha}")
    public ResponseEntity<List<CitaResponse>> obtenerCitasDelDia(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return ResponseEntity.ok(citaService.obtenerCitasDelDia(fecha));
    }

    /**
     * Obtener citas en un rango (para calendario Angular)
     * GET http://localhost:8080/api/citas/rango?inicio=2025-11-01&fin=2025-11-30
     */
    @GetMapping("/rango")
    public ResponseEntity<List<CitaResponse>> obtenerCitasEnRango(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin
    ) {
        return ResponseEntity.ok(citaService.obtenerCitasEnRango(inicio, fin));
    }

    /**
     * Obtener citas de un cliente por email
     * GET http://localhost:8080/api/citas/cliente/juan@email.com
     */
    @GetMapping("/cliente/{email}")
    public ResponseEntity<List<CitaResponse>> obtenerCitasPorEmail(@PathVariable String email) {
        return ResponseEntity.ok(citaService.obtenerCitasPorEmail(email));
    }

    /**
     * Verificar disponibilidad de un día
     * GET http://localhost:8080/api/citas/disponibilidad/2025-11-18
     */
    @GetMapping("/disponibilidad/{fecha}")
    public ResponseEntity<DisponibilidadResponse> verificarDisponibilidad(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        return ResponseEntity.ok(citaService.verificarDisponibilidad(fecha));
    }

    // ==================== UPDATE ====================

    /**
     * Actualizar cita existente
     * PUT http://localhost:8080/api/citas/1
     * Body: CitaRequest JSON
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarCita(
            @PathVariable Long id,
            @RequestBody CitaRequest request
    ) {
        try {
            CitaResponse citaActualizada = citaService.actualizarCita(id, request);
            return ResponseEntity.ok(citaActualizada);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(crearMensajeError(e.getMessage()));
        }
    }

    /**
     * Confirmar cita
     * PATCH http://localhost:8080/api/citas/1/confirmar
     */
    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<?> confirmarCita(@PathVariable Long id) {
        try {
            CitaResponse cita = citaService.confirmarCita(id);
            return ResponseEntity.ok(cita);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(crearMensajeError(e.getMessage()));
        }
    }

    /**
     * Cancelar cita (cambia estado, no elimina)
     * PATCH http://localhost:8080/api/citas/1/cancelar
     */
    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelarCita(@PathVariable Long id) {
        try {
            CitaResponse cita = citaService.cancelarCita(id);
            return ResponseEntity.ok(cita);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(crearMensajeError(e.getMessage()));
        }
    }

    // ==================== DELETE ====================

    /**
     * Eliminar cita permanentemente
     * DELETE http://localhost:8080/api/citas/1
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarCita(@PathVariable Long id) {
        try {
            citaService.eliminarCita(id);
            return ResponseEntity.ok(crearMensajeExito("Cita eliminada exitosamente"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(crearMensajeError(e.getMessage()));
        }
    }

    // ==================== MÉTODOS AUXILIARES ====================

    /**
     * Crea un mensaje de error con formato JSON
     */
    private Map<String, Object> crearMensajeError(String mensaje) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", mensaje);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }

    /**
     * Crea un mensaje de éxito con formato JSON
     */
    private Map<String, Object> crearMensajeExito(String mensaje) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", mensaje);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
    @GetMapping("/test-google-calendar")
    public ResponseEntity<?> testGoogleCalendar() {
        try {
            // Crear cita de prueba
            CitaRequest request = new CitaRequest();
            request.setNombreCliente("Test Google Calendar");
            request.setEmailCliente("test@example.com");
            request.setTelefonoCliente("555-0123");
            request.setServicioCita("Boat Detailing - TEST");
            request.setFecha(LocalDate.now().plusDays(1));
            request.setHora(java.time.LocalTime.of(10, 0));
            request.setMensaje("Prueba de integración con Google Calendar");
            request.setDireccion("123 Test Street");
            request.setCiudad("Miami");
            request.setEstado("FL");
            request.setCodigoPostal("33101");

            CitaResponse cita = citaService.crearCita(request);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "✅ Cita creada exitosamente");
            response.put("citaId", cita.getId());
            response.put("googleEventId", cita.getGoogleEventId());

            if (cita.getGoogleEventId() != null) {
                response.put("googleCalendarLink", "https://calendar.google.com/calendar/r");
                response.put("status", "✅ Sincronizado con Google Calendar");
            } else {
                response.put("status", "⚠️ Guardado en BD pero NO sincronizado con Google Calendar");
                response.put("hint", "Revisa los logs del servidor para ver el error");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(crearMensajeError("Error: " + e.getMessage()));
        }
    }
}