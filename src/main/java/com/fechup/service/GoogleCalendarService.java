package com.fechup.service;

import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.fechup.modelos.AgendarCitas;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

@Slf4j
@Service

public class GoogleCalendarService {

    private final Calendar calendarService;

    @Value("${google.calendar.id:primary}")
    private String calendarId;

    @Value("${google.calendar.timezone:America/New_York}")
    private String timeZone;

    @Value("${google.calendar.enabled:false}")
    private boolean googleCalendarEnabled;

    // Constructor con @Autowired(required = false) para que sea opcional
    public GoogleCalendarService(@Autowired(required = false) Calendar calendarService) {
        this.calendarService = calendarService;
        if (calendarService == null) {
            log.warn("⚠️ Google Calendar Service NO está disponible. Las citas solo se guardarán en la base de datos.");
        } else {
            log.info("✅ Google Calendar Service está disponible y activo.");
        }
    }

    /**
     * Verifica si Google Calendar está disponible
     */
    private boolean isGoogleCalendarAvailable() {
        return calendarService != null && googleCalendarEnabled;
    }

    /**
     * Crea un evento en Google Calendar
     */
    public String crearEvento(AgendarCitas cita) {
        if (!isGoogleCalendarAvailable()) {
            log.debug("⏭️ Google Calendar deshabilitado - evento no creado");
            return null;
        }

        try {
            Event event = construirEvento(cita);

            // Crear evento en Google Calendar
            Event createdEvent = calendarService.events()
                    .insert(calendarId, event)
                    .execute();

            log.info("✅ Evento creado en Google Calendar con ID: {}", createdEvent.getId());
            return createdEvent.getId();

        } catch (Exception e) {
            log.error("❌ Error al crear evento en Google Calendar para cita ID {}: {}",
                    cita.getId(), e.getMessage());
            // No lanzar excepción - permitir que la cita se guarde sin Google Calendar
            return null;
        }
    }

    /**
     * Actualiza un evento existente en Google Calendar
     */
    public void actualizarEvento(AgendarCitas cita) {
        if (!isGoogleCalendarAvailable()) {
            log.debug("⏭️ Google Calendar deshabilitado - evento no actualizado");
            return;
        }

        if (cita.getGoogleEventId() == null) {
            log.warn("⚠️ No se puede actualizar evento: la cita ID {} no tiene googleEventId", cita.getId());
            return;
        }

        try {
            // Obtener el evento existente
            Event eventoExistente = calendarService.events()
                    .get(calendarId, cita.getGoogleEventId())
                    .execute();

            // Construir evento actualizado con los nuevos datos
            Event eventoActualizado = construirEvento(cita);

            // Mantener el ID del evento original
            eventoActualizado.setId(eventoExistente.getId());

            // Actualizar el evento en Google Calendar
            calendarService.events()
                    .update(calendarId, cita.getGoogleEventId(), eventoActualizado)
                    .execute();

            log.info("✅ Evento actualizado en Google Calendar con ID: {}", cita.getGoogleEventId());

        } catch (Exception e) {
            log.error("❌ Error al actualizar evento en Google Calendar para cita ID {}: {}",
                    cita.getId(), e.getMessage());
            // No lanzar excepción - permitir que la cita se actualice sin Google Calendar
        }
    }

    /**
     * Elimina un evento de Google Calendar
     */
    public void eliminarEvento(String eventId) {
        if (!isGoogleCalendarAvailable()) {
            log.debug("⏭️ Google Calendar deshabilitado - evento no eliminado");
            return;
        }

        if (eventId == null || eventId.trim().isEmpty()) {
            log.warn("⚠️ No se puede eliminar evento: eventId es nulo o vacío");
            return;
        }

        try {
            calendarService.events()
                    .delete(calendarId, eventId)
                    .execute();

            log.info("✅ Evento eliminado de Google Calendar con ID: {}", eventId);

        } catch (Exception e) {
            log.error("❌ Error al eliminar evento de Google Calendar con ID {}: {}",
                    eventId, e.getMessage());
            // No lanzar excepción - permitir que la cita se elimine sin Google Calendar
        }
    }

    /**
     * Verifica si un evento existe en Google Calendar
     */
    public boolean existeEvento(String eventId) {
        if (!isGoogleCalendarAvailable() || eventId == null || eventId.trim().isEmpty()) {
            return false;
        }

        try {
            calendarService.events()
                    .get(calendarId, eventId)
                    .execute();
            return true;
        } catch (Exception e) {
            log.debug("Evento con ID {} no existe en Google Calendar", eventId);
            return false;
        }
    }

    // ==================== MÉTODOS AUXILIARES ====================

    /**
     * Construye un objeto Event de Google Calendar a partir de una cita
     */
    private Event construirEvento(AgendarCitas cita) {
        Event event = new Event()
                .setSummary(construirTitulo(cita))
                .setDescription(construirDescripcion(cita))
                .setLocation(construirUbicacion(cita));

        // Configurar fecha y hora de inicio
        LocalDateTime inicio = LocalDateTime.of(cita.getFecha(), cita.getHora());
        EventDateTime start = convertirAEventDateTime(inicio);
        event.setStart(start);

        // Configurar fecha y hora de fin (1 hora de duración por defecto)
        LocalDateTime fin = inicio.plusHours(1);
        EventDateTime end = convertirAEventDateTime(fin);
        event.setEnd(end);

        return event;
    }

    /**
     * Construye el título del evento
     */
    private String construirTitulo(AgendarCitas cita) {
        return cita.getServicioCita() + " - " + cita.getNombreCliente();
    }

    /**
     * Construye la descripción del evento con todos los detalles
     */
    private String construirDescripcion(AgendarCitas cita) {
        StringBuilder descripcion = new StringBuilder();

        descripcion.append("📋 DETALLES DE LA CITA\n\n");

        descripcion.append("👤 Cliente: ").append(cita.getNombreCliente()).append("\n");
        descripcion.append("📧 Email: ").append(cita.getEmailCliente()).append("\n");
        descripcion.append("📱 Teléfono: ").append(cita.getTelefonoCliente()).append("\n");
        descripcion.append("🔧 Servicio: ").append(cita.getServicioCita()).append("\n");

        if (cita.getMensaje() != null && !cita.getMensaje().trim().isEmpty()) {
            descripcion.append("\n📝 Notas:\n").append(cita.getMensaje()).append("\n");
        }

        if (cita.getDireccion() != null && !cita.getDireccion().trim().isEmpty()) {
            descripcion.append("\n📍 Dirección:\n");
            descripcion.append(cita.getDireccion()).append("\n");
            if (cita.getCiudad() != null) {
                descripcion.append(cita.getCiudad());
                if (cita.getEstado() != null) {
                    descripcion.append(", ").append(cita.getEstado());
                }
                if (cita.getCodigoPostal() != null) {
                    descripcion.append(" ").append(cita.getCodigoPostal());
                }
                descripcion.append("\n");
            }
        }

        descripcion.append("\n🔖 Estado: ").append(cita.getEstadoCita());

        return descripcion.toString();
    }

    /**
     * Construye la ubicación del evento
     */
    private String construirUbicacion(AgendarCitas cita) {
        if (cita.getDireccion() == null || cita.getDireccion().trim().isEmpty()) {
            return null;
        }

        StringBuilder ubicacion = new StringBuilder();
        ubicacion.append(cita.getDireccion());

        if (cita.getCiudad() != null && !cita.getCiudad().trim().isEmpty()) {
            ubicacion.append(", ").append(cita.getCiudad());
        }

        if (cita.getEstado() != null && !cita.getEstado().trim().isEmpty()) {
            ubicacion.append(", ").append(cita.getEstado());
        }

        if (cita.getCodigoPostal() != null && !cita.getCodigoPostal().trim().isEmpty()) {
            ubicacion.append(" ").append(cita.getCodigoPostal());
        }

        return ubicacion.toString();
    }

    /**
     * Convierte LocalDateTime a EventDateTime de Google Calendar
     */
    private EventDateTime convertirAEventDateTime(LocalDateTime localDateTime) {
        // ✅ CRUCIAL: Usar explícitamente la zona horaria de Florida/New York
        ZoneId floridaZone = ZoneId.of("America/New_York");

        // Convertir el LocalDateTime (que viene del frontend en hora de Florida)
        // a ZonedDateTime con la zona correcta
        ZonedDateTime zonedDateTime = localDateTime.atZone(floridaZone);

        // Convertir a Date para Google Calendar API
        Date date = Date.from(zonedDateTime.toInstant());

        return new EventDateTime()
                .setDateTime(new DateTime(date))
                .setTimeZone("America/New_York");
    }
}