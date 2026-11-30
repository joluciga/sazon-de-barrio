package com.sazondebarrio.service;

import com.sazondebarrio.exception.ReservaNoEncontradaException;
import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.model.Usuario;
import com.sazondebarrio.model.EstadoReserva;
import com.sazondebarrio.repository.ReservaRepository;
import com.sazondebarrio.repository.UsuarioRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ReservaService {
    public static final ZoneId ZONA_RESTAURANTE = ZoneId.of("America/Lima");
    public static final LocalTime APERTURA = LocalTime.of(12, 0);
    public static final LocalTime ULTIMA_RESERVA = LocalTime.of(20, 0);
    public static final DayOfWeek DIA_CERRADO = DayOfWeek.MONDAY;

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AsignacionMesaService asignaciones;
    private final FinalizacionReservaService finalizacion;
    private final ApplicationEventPublisher eventos;

    public ReservaService(ReservaRepository reservaRepository,
                          UsuarioRepository usuarioRepository,
                          AsignacionMesaService asignaciones,
                          FinalizacionReservaService finalizacion,
                          ApplicationEventPublisher eventos) {
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.asignaciones = asignaciones;
        this.finalizacion = finalizacion;
        this.eventos = eventos;
    }

    @Transactional
    public Reserva guardar(Reserva reserva, String correo) {
        validarHorario(reserva);
        Usuario usuario = obtenerUsuario(correo);
        reserva.setId(null);
        reserva.setUsuario(usuario);
        reserva.setEstado(EstadoReserva.PENDIENTE);
        Reserva guardada = reservaRepository.save(reserva);
        notificar(guardada, EstadoReserva.PENDIENTE);
        return guardada;
    }

    public List<Reserva> listar() {
        finalizacion.finalizarVencidas();
        return reservaRepository.findAllByOrderByIdAsc();
    }

    public Map<Long, String> listarAsignaciones() {
        return asignaciones.listarAsignaciones();
    }

    public List<Reserva> listarPorUsuario(String correo) {
        finalizacion.finalizarVencidas();
        return reservaRepository.findByUsuario_CorreoOrderByFechaAscHoraAsc(correo);
    }

    public Reserva buscarPorId(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new ReservaNoEncontradaException(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reserva actualizar(Long id, Reserva datos) {
        asignaciones.bloquearMesas();
        Reserva existente = buscarPorId(id);
        if (existente.getEstado() == EstadoReserva.CANCELADA || esFinalizada(existente)) {
            throw new IllegalStateException("No se puede editar una reserva cancelada o finalizada.");
        }
        validarHorario(datos);
        if (existente.getEstado() == EstadoReserva.CONFIRMADA
                && (!Objects.equals(existente.getFecha(), datos.getFecha())
                || !Objects.equals(existente.getHora(), datos.getHora())
                || !Objects.equals(existente.getPersonas(), datos.getPersonas())
                || !asignaciones.tieneAsignacion(id))) {
            asignaciones.quitarAsignaciones(id);
            asignaciones.regularizarDia(datos.getFecha(), id);
            asignaciones.asignar(id, datos.getFecha(), datos.getHora(), datos.getPersonas(), false);
        }
        existente.setNombre(datos.getNombre());
        existente.setCorreo(datos.getCorreo());
        existente.setTelefono(datos.getTelefono());
        existente.setFecha(datos.getFecha());
        existente.setHora(datos.getHora());
        existente.setPersonas(datos.getPersonas());
        existente.setComentarios(datos.getComentarios());
        return reservaRepository.save(existente);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        asignaciones.bloquearMesas();
        Reserva reserva = buscarPorId(id);
        if (esFinalizada(reserva)) {
            throw new IllegalStateException("No se puede eliminar una reserva finalizada: se conserva su historial.");
        }
        reservaRepository.delete(reserva);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelarPropia(Long id, String correo) {
        asignaciones.bloquearMesas();
        Usuario usuario = obtenerUsuario(correo);
        int modificadas = reservaRepository.cambiarEstadoPropio(id, usuario.getId(),
                EstadoReserva.PENDIENTE, EstadoReserva.CANCELADA);
        if (modificadas == 0) {
            throw new AccessDeniedException("No puedes cancelar esta reserva.");
        }
        notificar(buscarPorId(id), EstadoReserva.CANCELADA);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirmar(Long id) {
        asignaciones.bloquearMesas();
        Reserva reserva = buscarPorId(id);
        if (esFinalizada(reserva)) {
            throw new IllegalStateException("Esta reserva ya terminó.");
        }
        boolean regularizacion = reserva.getEstado() == EstadoReserva.CONFIRMADA
                && !asignaciones.tieneAsignacion(id);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE && !regularizacion) {
            throw new IllegalStateException("La reserva no está pendiente o ya tiene mesas asignadas.");
        }
        if (regularizacion) {
            if (!reserva.getFecha().atTime(reserva.getHora()).plusHours(AsignacionMesaService.DURACION_HORAS)
                    .isAfter(LocalDateTime.now(ZONA_RESTAURANTE))) {
                throw new IllegalStateException("Esta reserva anterior ya terminó; no requiere asignación.");
            }
        } else {
            validarHorario(reserva);
        }
        asignaciones.regularizarDia(reserva.getFecha(), id);
        asignaciones.asignar(id, reserva.getFecha(), reserva.getHora(), reserva.getPersonas(), false);
        if (!regularizacion) {
            int modificadas = reservaRepository.cambiarEstado(id,
                    EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA);
            if (modificadas == 0) {
                throw new IllegalStateException("La reserva ya no está pendiente.");
            }
            notificar(reserva, EstadoReserva.CONFIRMADA);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelarAdmin(Long id) {
        asignaciones.bloquearMesas();
        Reserva reserva = buscarPorId(id);
        if (esFinalizada(reserva)) {
            throw new IllegalStateException("No se puede cancelar una reserva finalizada.");
        }
        int modificadas = reservaRepository.cancelarReservaAdmin(id, EstadoReserva.CANCELADA,
                List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA));
        if (modificadas == 0) {
            throw new IllegalStateException("La reserva no existe o ya está cancelada.");
        }
        notificar(reserva, EstadoReserva.CANCELADA);
        // Se conserva la asociación histórica. Solo las CONFIRMADAS ocupan mesas.
    }

    private void notificar(Reserva reserva, EstadoReserva estado) {
        Usuario titular = reserva.getUsuario();
        if (titular != null) {
            eventos.publishEvent(new CambioReserva(reserva.getId(), titular.getCorreo(),
                    reserva.getFecha(), reserva.getHora(), estado));
        }
    }

    public boolean esFinalizada(Reserva reserva) {
        return reserva.getEstado() == EstadoReserva.FINALIZADA
                || (reserva.getEstado() == EstadoReserva.CONFIRMADA
                && !reserva.getFecha().atTime(reserva.getHora())
                .plusHours(AsignacionMesaService.DURACION_HORAS)
                .isAfter(LocalDateTime.now(ZONA_RESTAURANTE)));
    }

    private Usuario obtenerUsuario(String correo) {
        return usuarioRepository.findByCorreo(correo).filter(Usuario::isActivo)
                .orElseThrow(() -> new AccessDeniedException("Usuario no autorizado."));
    }

    private void validarHorario(Reserva reserva) {
        if (reserva.getFecha() == null || reserva.getHora() == null || reserva.getPersonas() == null
                || reserva.getPersonas() < 1 || reserva.getPersonas() > 12
                || esDiaCerrado(reserva.getFecha()) || estaFueraDeHorario(reserva.getHora())
                || yaPaso(reserva.getFecha(), reserva.getHora())) {
            throw new IllegalStateException("Fecha, horario o cantidad de personas inválidos. Reservas de martes a domingo, de 12:00 a 20:00.");
        }
    }

    public boolean esDiaCerrado(LocalDate fecha) {
        return fecha.getDayOfWeek() == DIA_CERRADO;
    }

    public boolean estaFueraDeHorario(LocalTime hora) {
        return hora.isBefore(APERTURA) || hora.isAfter(ULTIMA_RESERVA);
    }

    public boolean yaPaso(LocalDate fecha, LocalTime hora) {
        return LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now(ZONA_RESTAURANTE));
    }
}
