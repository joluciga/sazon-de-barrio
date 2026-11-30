package com.sazondebarrio.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Map;

@Service
public class DisponibilidadMesaService {
    private final JdbcTemplate jdbc;

    public DisponibilidadMesaService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public Vista consultar(LocalDate fecha, LocalTime hora) {
        var inicio = fecha.atTime(hora);
        var fin = inicio.plusHours(AsignacionMesaService.DURACION_HORAS);
        // Leer las mesas y las reservas de la fecha dentro de una misma transacción.
        var mesas = jdbc.query("SELECT id, numero, capacidad, activa FROM mesa ORDER BY numero",
                (rs, n) -> new MesaBase(rs.getLong("id"), rs.getInt("numero"),
                        rs.getInt("capacidad"), rs.getBoolean("activa")));
        var filas = jdbc.query("""
                SELECT r.id, r.hora, r.personas, rm.mesa_id
                FROM reserva r LEFT JOIN reserva_mesa rm ON rm.reserva_id = r.id
                WHERE r.fecha = ? AND r.estado = 'CONFIRMADA'
                ORDER BY r.id, rm.mesa_id
                """, (rs, n) -> new Fila(rs.getLong("id"), rs.getTime("hora").toLocalTime(),
                rs.getInt("personas"), rs.getObject("mesa_id", Long.class)), Date.valueOf(fecha));
        Map<Long, List<Fila>> reservas = new LinkedHashMap<>();
        for (var f : filas) {
            var otro = fecha.atTime(f.hora());
            if (inicio.isBefore(otro.plusHours(AsignacionMesaService.DURACION_HORAS)) && otro.isBefore(fin)) {
                reservas.computeIfAbsent(f.id(), k -> new ArrayList<>()).add(f);
            }
        }
        Map<Long, List<String>> ocupaciones = new LinkedHashMap<>();
        List<String> incidencias = new ArrayList<>();
        for (var entrada : reservas.entrySet()) {
            String codigo = String.format("RES-%04d", entrada.getKey());
            int capacidad = 0;
            for (var f : entrada.getValue()) {
                if (f.mesaId() == null) continue;
                ocupaciones.computeIfAbsent(f.mesaId(), k -> new ArrayList<>()).add(codigo);
                capacidad += mesas.stream().filter(m -> m.id() == f.mesaId() && m.activa())
                        .mapToInt(MesaBase::capacidad).sum();
            }
            if (capacidad < entrada.getValue().get(0).personas()) incidencias.add(codigo);
        }
        var resultado = mesas.stream().map(m -> {
            var codigos = ocupaciones.getOrDefault(m.id(), List.of());
            String estado = !m.activa() ? "INACTIVA" : !codigos.isEmpty() ? "RESERVADA"
                    : incidencias.isEmpty() ? "DISPONIBLE" : "POR VERIFICAR";
            return new MesaVista(m.numero(), m.capacidad(), estado, String.join(", ", codigos));
        }).toList();
        return new Vista(resultado, incidencias);
    }
    private record MesaBase(long id, int numero, int capacidad, boolean activa) { }
    private record Fila(long id, LocalTime hora, int personas, Long mesaId) { }
    public record MesaVista(int numero, int capacidad, String estado, String reservas) { }
    public record Vista(List<MesaVista> mesas, List<String> incidencias) { }
}
