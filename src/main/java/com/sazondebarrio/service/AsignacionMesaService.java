package com.sazondebarrio.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AsignacionMesaService {
    public static final int DURACION_HORAS = 2;
    private final JdbcTemplate jdbc;

    public AsignacionMesaService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Todas las operaciones de reservas que cambian disponibilidad toman
    // los bloqueos en el mismo orden y dentro de la misma transacción.
    @Transactional(propagation = Propagation.MANDATORY)
    public void bloquearMesas() {
        jdbc.queryForList("SELECT id FROM mesa ORDER BY id FOR UPDATE", Long.class);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void quitarAsignaciones(Long reservaId) {
        jdbc.update("DELETE FROM reserva_mesa WHERE reserva_id = ?", reservaId);
    }

    public boolean tieneAsignacion(Long reservaId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM reserva_mesa WHERE reserva_id = ?",
                Long.class, reservaId) > 0;
    }

    // Regulariza las confirmaciones anteriores que siguen vigentes en la fecha.
    // El llamador debe haber bloqueado las mesas. Si no caben, se revierte todo.
    @Transactional(propagation = Propagation.MANDATORY)
    public void regularizarDia(LocalDate fecha, Long excluirId) {
        var antiguas = jdbc.query("""
                SELECT r.id, r.hora, r.personas FROM reserva r
                WHERE r.fecha = ? AND r.estado = 'CONFIRMADA' AND r.id <> ?
                  AND NOT EXISTS (SELECT 1 FROM reserva_mesa rm WHERE rm.reserva_id = r.id)
                ORDER BY r.hora, r.id
                """, (rs, n) -> new PendienteAsignacion(rs.getLong("id"),
                        rs.getTime("hora").toLocalTime(), rs.getInt("personas")),
                Date.valueOf(fecha), excluirId);
        for (var antigua : antiguas) {
            if (!fecha.atTime(antigua.hora()).plusHours(DURACION_HORAS).isAfter(LocalDateTime.now(ReservaService.ZONA_RESTAURANTE))) {
                continue;
            }
            try {
                asignar(antigua.id(), fecha, antigua.hora(), antigua.personas(), false);
            } catch (IllegalStateException e) {
                throw new IllegalStateException("No se puede asignar la reserva anterior RES-"
                        + String.format("%04d", antigua.id())
                        + ". Revisa su fecha, hora o cantidad de personas antes de confirmar otras reservas.");
            }
        }
    }

    // Sustituye las asignaciones solo si hay capacidad suficiente.
    // Una excepción revierte también cualquier cambio de estado o de fecha.
    @Transactional(propagation = Propagation.MANDATORY)
    public void asignar(Long reservaId, LocalDate fecha, LocalTime hora, int personas,
                        boolean reemplazar) {
        if (personas < 1 || personas > 12) {
            throw new IllegalStateException("La reserva debe ser de 1 a 12 personas.");
        }
        var activas = jdbc.query("SELECT id, numero, capacidad FROM mesa WHERE activa = TRUE ORDER BY id FOR UPDATE",
                (rs, n) -> new SelectorMesas.Mesa(rs.getLong("id"), rs.getInt("numero"), rs.getInt("capacidad")));
        var ocupaciones = jdbc.query("""
                SELECT rm.mesa_id, r.hora FROM reserva_mesa rm
                JOIN reserva r ON r.id = rm.reserva_id
                WHERE r.fecha = ? AND r.estado = 'CONFIRMADA' AND r.id <> ?
                """, (rs, n) -> new Ocupacion(rs.getLong("mesa_id"), rs.getTime("hora").toLocalTime()),
                Date.valueOf(fecha), reservaId);
        LocalDateTime inicio = fecha.atTime(hora);
        LocalDateTime fin = inicio.plusHours(DURACION_HORAS);
        Set<Long> ocupadas = new HashSet<>();
        for (var o : ocupaciones) {
            LocalDateTime otroInicio = fecha.atTime(o.hora());
            if (inicio.isBefore(otroInicio.plusHours(DURACION_HORAS)) && otroInicio.isBefore(fin)) {
                ocupadas.add(o.mesaId());
            }
        }
        var libres = activas.stream().filter(m -> !ocupadas.contains(m.id())).toList();
        var seleccion = SelectorMesas.elegir(libres, personas);
        if (seleccion.isEmpty()) {
            throw new IllegalStateException("No hay mesas suficientes para " + personas
                    + " personas en ese horario. Elige otra hora o fecha.");
        }
        if (reemplazar) {
            jdbc.update("DELETE FROM reserva_mesa WHERE reserva_id = ?", reservaId);
        }
        for (var mesa : seleccion) {
            jdbc.update("INSERT INTO reserva_mesa (reserva_id, mesa_id) VALUES (?, ?)", reservaId, mesa.id());
        }
    }

    public Map<Long, String> listarAsignaciones() {
        Map<Long, List<Integer>> numeros = new LinkedHashMap<>();
        jdbc.query("""
                SELECT rm.reserva_id, m.numero FROM reserva_mesa rm
                JOIN mesa m ON m.id = rm.mesa_id ORDER BY rm.reserva_id, m.numero
                """, rs -> {
            numeros.computeIfAbsent(rs.getLong("reserva_id"), k -> new ArrayList<>()).add(rs.getInt("numero"));
        });
        Map<Long, String> resultado = new LinkedHashMap<>();
        numeros.forEach((id, lista) -> resultado.put(id, lista.stream().map(n -> "Mesa " + n)
                .collect(Collectors.joining(", "))));
        return resultado;
    }

    private record Ocupacion(long mesaId, LocalTime hora) { }
    private record PendienteAsignacion(long id, LocalTime hora, int personas) { }
}
