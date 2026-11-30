package com.sazondebarrio.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class FinalizacionReservaService {
    private final JdbcTemplate jdbc;
    private final AsignacionMesaService asignaciones;

    public FinalizacionReservaService(JdbcTemplate jdbc, AsignacionMesaService asignaciones) {
        this.jdbc = jdbc;
        this.asignaciones = asignaciones;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void finalizarVencidas() {
        // Usa el mismo orden de bloqueos que la confirmación y la edición.
        asignaciones.bloquearMesas();
        LocalDateTime limite = LocalDateTime.now(ReservaService.ZONA_RESTAURANTE)
                .minusHours(AsignacionMesaService.DURACION_HORAS);
        jdbc.update("""
                UPDATE reserva
                SET estado = 'FINALIZADA'
                WHERE estado = 'CONFIRMADA'
                  AND TIMESTAMP(fecha, hora) <= ?
                """, limite);
        // No se borran las asignaciones: quedan como historial.
    }
}
