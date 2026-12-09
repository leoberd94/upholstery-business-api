package com.fechup.service;

import com.fechup.Request.CitaRequest;
import com.fechup.response.CitaResponse;
import com.fechup.response.DisponibilidadResponse;
import com.fechup.interfaces.RepositoryCitas;
import com.fechup.interfaces.CustomerRepository;
import com.fechup.modelos.AgendarCitas;
import com.fechup.modelos.Customer;
import com.fechup.modelos.EstadoCita;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CitaServices {

    private static final long MAX_CITAS_POR_DIA = 8;
    private final RepositoryCitas citasRepositorio;
    private final GoogleCalendarService googleCalendarService;
    private final CustomerRepository customerRepository;

    // ⭐ NUEVO MÉTODO - Crear o actualizar Customer desde una cita
    private Customer crearOActualizarCustomer(CitaRequest request) {
        // 1. Buscar si ya existe un customer con ese email
        Customer customer = customerRepository.findByEmailCustomer(request.getEmailCliente())
                .orElse(null);

        if (customer != null) {
            // Si existe, actualizar sus datos
            customer.setNameCustomer(request.getNombreCliente());
            customer.setPhone(request.getTelefonoCliente());
            customer.setAddressLine1(request.getDireccion());
            customer.setCity(request.getCiudad());
            customer.setState(request.getEstado());
            customer.setZipCode(request.getCodigoPostal());
            customer.setActive(true);

            System.out.println("✅ Actualizando customer existente: " + customer.getEmailCustomer());
        } else {
            // Si no existe, crear uno nuevo
            customer = Customer.builder()
                    .nameCustomer(request.getNombreCliente())
                    .emailCustomer(request.getEmailCliente())
                    .phone(request.getTelefonoCliente())
                    .addressLine1(request.getDireccion())
                    .city(request.getCiudad())
                    .state(request.getEstado())
                    .zipCode(request.getCodigoPostal())
                    .country("United States")
                    .notes("Auto-created from Appointment Form (" + request.getServicioCita() + ")")
                    .active(true)
                    .build();

            System.out.println("✅ Creando nuevo customer: " + customer.getEmailCustomer());
        }

        // Guardar y retornar
        return customerRepository.save(customer);
    }

    /**
     * Crear nueva cita + Customer automático
     */
    @Transactional
    public CitaResponse crearCita(CitaRequest request) {
        // 1. Validar que la fecha no sea en el pasado
        LocalDate hoy = LocalDate.now();
        if (request.getFecha().isBefore(hoy)) {
            throw new RuntimeException("No se puede agendar citas en fechas pasadas");
        }

        // 2. Validar que no se hayan alcanzado las 8 citas del día
        long citasDelDia = citasRepositorio.contarCitasPorDia(request.getFecha());
        if (citasDelDia >= MAX_CITAS_POR_DIA) {
            throw new RuntimeException("Ya se alcanzó el límite de " + MAX_CITAS_POR_DIA + " citas para este día");
        }

        // 3. Validar que no exista cita a la misma hora
        if (citasRepositorio.existsByFechaAndHoraAndEstadoCitaNot(
                request.getFecha(),
                request.getHora(),
                EstadoCita.CANCELADA)) {
            throw new RuntimeException("Ya existe una cita a esta hora");
        }

        // ⭐ 4. Crear o actualizar Customer automáticamente
        try {
            Customer customer = crearOActualizarCustomer(request);
            System.out.println("✅ Customer procesado: " + customer.getId());
        } catch (Exception e) {
            System.err.println("⚠️ Error al crear/actualizar customer: " + e.getMessage());
            // No lanzar excepción - permitir que la cita se cree aunque falle el customer
        }

        // 5. Crear la cita
        AgendarCitas cita = new AgendarCitas();
        cita.setNombreCliente(request.getNombreCliente());
        cita.setEmailCliente(request.getEmailCliente());
        cita.setTelefonoCliente(request.getTelefonoCliente());
        cita.setFecha(request.getFecha());
        cita.setHora(request.getHora());
        cita.setServicioCita(request.getServicioCita());
        cita.setMensaje(request.getMensaje());
        cita.setDireccion(request.getDireccion());
        cita.setCiudad(request.getCiudad());
        cita.setEstado(request.getEstado());
        cita.setCodigoPostal(request.getCodigoPostal());
        cita.setEstadoCita(EstadoCita.PENDIENTE);

        cita.setUtmSource(request.getUtmSource());
        cita.setUtmMedium(request.getUtmMedium());
        cita.setUtmCampaing(request.getUtmCampaign());
        cita.setUtmTerm(request.getUtmTerm());
        cita.setUtmContent(request.getUtmContent());

        // 6. Guardar en base de datos
        AgendarCitas citaGuardada = citasRepositorio.save(cita);

        // 7. Crear evento en Google Calendar
        try {
            String googleEventId = googleCalendarService.crearEvento(citaGuardada);
            citaGuardada.setGoogleEventId(googleEventId);
            citaGuardada = citasRepositorio.save(citaGuardada);
        } catch (Exception e) {
            System.err.println("Error al crear evento en Google Calendar: " + e.getMessage());
        }

        return convertirAResponse(citaGuardada);
    }

    /**
     * Verificar disponibilidad de un día
     */
    public DisponibilidadResponse verificarDisponibilidad(LocalDate fecha) {
        long citasOcupadas = citasRepositorio.contarCitasPorDia(fecha);
        int citasDisponibles = Math.toIntExact(MAX_CITAS_POR_DIA - (int) citasOcupadas);
        boolean disponible = citasDisponibles > 0;

        String mensaje;
        if (citasDisponibles == 8) {
            mensaje = "Día completamente disponible (8 espacios libres)";
        } else if (citasDisponibles == 1) {
            mensaje = "Queda 1 espacio disponible";
        } else {
            mensaje = "Día completamente ocupado";
        }

        return new DisponibilidadResponse(
                fecha,
                disponible,
                (int) citasOcupadas,
                citasDisponibles,
                mensaje
        );
    }

    /**
     * Obtener todas las citas activas
     */
    public List<CitaResponse> obtenerTodasActivas() {
        return citasRepositorio.findByEstadoCitaNotOrderByFechaDescHoraDesc(EstadoCita.CANCELADA).stream()
                .map(this::convertirAResponse)
                .collect(Collectors.toList());
    }

    /**
     * Obtener citas de un día específico
     */
    public List<CitaResponse> obtenerCitasDelDia(LocalDate fecha) {
        return citasRepositorio.findByFechaAndEstadoCitaNotOrderByHora(fecha, EstadoCita.CANCELADA).stream()
                .map(this::convertirAResponse)
                .collect(Collectors.toList());
    }

    /**
     * Obtener citas en un rango de fechas (para calendario Angular)
     */
    public List<CitaResponse> obtenerCitasEnRango(LocalDate inicio, LocalDate fin) {
        return citasRepositorio.obtenerCitasEnRango(inicio, fin).stream()
                .map(this::convertirAResponse)
                .collect(Collectors.toList());
    }

    /**
     * Obtener cita por ID
     */
    public CitaResponse obtenerPorId(Long id) {
        AgendarCitas cita = citasRepositorio.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada"));
        return convertirAResponse(cita);
    }

    /**
     * Obtener citas de un cliente por email
     */
    public List<CitaResponse> obtenerCitasPorEmail(String email) {
        return citasRepositorio.findByEmailClienteOrderByFechaDescHoraDesc(email).stream()
                .map(this::convertirAResponse)
                .collect(Collectors.toList());
    }

    /**
     * Actualizar cita existente (UPDATE) + actualizar Customer
     */
    @Transactional
    public CitaResponse actualizarCita(Long id, CitaRequest request) {
        // 1. Buscar la cita existente
        AgendarCitas citaExistente = citasRepositorio.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con ID: " + id));

        // 2. Validar que no esté cancelada
        if (citaExistente.getEstadoCita() == EstadoCita.CANCELADA) {
            throw new RuntimeException("No se puede actualizar una cita cancelada");
        }

        // 3. Si cambió la fecha, validar que no sea en el pasado
        LocalDate hoy = LocalDate.now();
        if (request.getFecha().isBefore(hoy)) {
            throw new RuntimeException("No se puede actualizar a una fecha pasada");
        }

        // 4. Si cambió la fecha o la hora, validar disponibilidad
        boolean cambioFechaHora = !citaExistente.getFecha().equals(request.getFecha())
                || !citaExistente.getHora().equals(request.getHora());

        if (cambioFechaHora) {
            // Validar límite de citas del día (excluyendo la cita actual)
            long citasDelDia = citasRepositorio.contarCitasPorDia(request.getFecha());
            // Si la cita original era del mismo día, no contarla
            if (citaExistente.getFecha().equals(request.getFecha())) {
                citasDelDia--;
            }

            if (citasDelDia >= MAX_CITAS_POR_DIA) {
                throw new RuntimeException("Ya se alcanzó el límite de " + MAX_CITAS_POR_DIA + " citas para este día");
            }

            // Validar que no exista otra cita a la misma hora (excluyendo la cita actual)
            boolean existeOtraCita = citasRepositorio.existsByFechaAndHoraAndEstadoCitaNot(
                    request.getFecha(),
                    request.getHora(),
                    EstadoCita.CANCELADA);

            if (existeOtraCita && (!citaExistente.getFecha().equals(request.getFecha())
                    || !citaExistente.getHora().equals(request.getHora()))) {
                throw new RuntimeException("Ya existe una cita a esta hora");
            }
        }

        // ⭐ 5. Actualizar Customer si cambió el email o los datos
        try {
            Customer customer = crearOActualizarCustomer(request);
            System.out.println("✅ Customer actualizado desde cita: " + customer.getId());
        } catch (Exception e) {
            System.err.println("⚠️ Error al actualizar customer: " + e.getMessage());
        }

        // 6. Actualizar los campos
        mapearRequestACita(request, citaExistente);

        // 7. Guardar cambios
        AgendarCitas citaActualizada = citasRepositorio.save(citaExistente);

        // 8. Actualizar evento en Google Calendar
        if (citaActualizada.getGoogleEventId() != null) {
            try {
                googleCalendarService.actualizarEvento(citaActualizada);
            } catch (Exception e) {
                System.err.println("Error al actualizar evento en Google Calendar: " + e.getMessage());
            }
        }

        return convertirAResponse(citaActualizada);
    }

    /**
     * Eliminar cita permanentemente de la base de datos (DELETE)
     */
    @Transactional
    public void eliminarCita(Long id) {
        // 1. Verificar que la cita existe
        AgendarCitas cita = citasRepositorio.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con ID: " + id));

        // 2. Eliminar de Google Calendar primero
        if (cita.getGoogleEventId() != null) {
            try {
                googleCalendarService.eliminarEvento(cita.getGoogleEventId());
            } catch (Exception e) {
                System.err.println("Error al eliminar evento de Google Calendar: " + e.getMessage());
            }
        }

        // 3. Eliminar de la base de datos
        citasRepositorio.deleteById(id);
    }

    /**
     * Cancelar cita
     */
    @Transactional
    public CitaResponse cancelarCita(Long id) {
        AgendarCitas cita = citasRepositorio.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada"));

        cita.setEstadoCita(EstadoCita.CANCELADA);

        // Eliminar de Google Calendar
        if (cita.getGoogleEventId() != null) {
            try {
                googleCalendarService.eliminarEvento(cita.getGoogleEventId());
            } catch (Exception e) {
                System.err.println("Error al eliminar evento de Google Calendar: " + e.getMessage());
            }
        }

        AgendarCitas citaActualizada = citasRepositorio.save(cita);
        return convertirAResponse(citaActualizada);
    }

    /**
     * Confirmar cita
     */
    @Transactional
    public CitaResponse confirmarCita(Long id) {
        AgendarCitas cita = citasRepositorio.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada"));

        cita.setEstadoCita(EstadoCita.CONFIRMADA);
        AgendarCitas citaActualizada = citasRepositorio.save(cita);
        return convertirAResponse(citaActualizada);
    }

    /**
     * Mapea los datos del request a la entidad cita
     */
    private void mapearRequestACita(CitaRequest request, AgendarCitas cita) {
        cita.setNombreCliente(request.getNombreCliente());
        cita.setEmailCliente(request.getEmailCliente());
        cita.setTelefonoCliente(request.getTelefonoCliente());
        cita.setFecha(request.getFecha());
        cita.setHora(request.getHora());
        cita.setServicioCita(request.getServicioCita());
        cita.setMensaje(request.getMensaje());
        cita.setDireccion(request.getDireccion());
        cita.setCiudad(request.getCiudad());
        if (request.getEstado() != null) {
            cita.setEstado(request.getEstado());
        }
        cita.setCodigoPostal(request.getCodigoPostal());
    }

    /**
     * Convertir entidad a response
     */
    private CitaResponse convertirAResponse(AgendarCitas cita) {
        CitaResponse response = new CitaResponse();
        response.setId(cita.getId());
        response.setNombreCliente(cita.getNombreCliente());
        response.setEmailCliente(cita.getEmailCliente());
        response.setTelefonoCliente(cita.getTelefonoCliente());
        response.setFecha(cita.getFecha());
        response.setHora(cita.getHora());
        response.setServicio(cita.getServicioCita());
        response.setNotas(cita.getMensaje());
        response.setEstadoCita(cita.getEstadoCita());
        response.setCiudad(cita.getCiudad());
        response.setDireccion(cita.getDireccion());
        response.setEstado(cita.getEstado());
        response.setCodigoPostal(cita.getCodigoPostal());
        response.setUtmSource(cita.getUtmSource());
        response.setUtmMedium(cita.getUtmMedium());
        response.setUtmCampaign(cita.getUtmCampaing());
        response.setUtmTerm(cita.getUtmTerm());
        response.setUtmContent(cita.getUtmContent());
        if (cita.getDireccionCompleta() != null) {
            response.setDireccionCompleta(cita.getDireccionCompleta());
        }
        response.setGoogleEventId(cita.getGoogleEventId());
        response.setFechaCreacion(cita.getFechaCreacion());
        return response;
    }
}