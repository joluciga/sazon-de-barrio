package com.sazondebarrio.controller;

import com.sazondebarrio.service.DisponibilidadMesaService;
import com.sazondebarrio.service.ReservaService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

@RestController
public class DisponibilidadClienteController {
    private final DisponibilidadMesaService disponibilidad;

    public DisponibilidadClienteController(DisponibilidadMesaService disponibilidad) {
        this.disponibilidad = disponibilidad;
    }

    @GetMapping("/reservas/disponibilidad")
    public ResponseEntity<Resultado> consultar(
            @RequestParam(defaultValue = "") String fecha,
            @RequestParam(defaultValue = "") String hora,
            @RequestParam(defaultValue = "") String personas) {
        LocalDate dia;
        LocalTime inicio;
        int cantidad;
        try {
            dia = LocalDate.parse(fecha);
            inicio = LocalTime.parse(hora);
            cantidad = Integer.parseInt(personas);
        } catch (DateTimeParseException | NumberFormatException e) {
            return responder("INVALIDA", "Completa la fecha, hora y cantidad de personas.");
        }
        if (cantidad < 1 || cantidad > 12) {
            return responder("INVALIDA", "Selecciona entre 1 y 12 personas.");
        }
        if (dia.getDayOfWeek() == ReservaService.DIA_CERRADO) {
            return responder("INVALIDA", "El restaurante está cerrado los lunes.");
        }
        if (inicio.isBefore(ReservaService.APERTURA) || inicio.isAfter(ReservaService.ULTIMA_RESERVA)) {
            return responder("INVALIDA", "Selecciona una hora entre las 12:00 y las 20:00.");
        }
        if (dia.atTime(inicio).isBefore(LocalDateTime.now(ReservaService.ZONA_RESTAURANTE))) {
            return responder("INVALIDA", "Selecciona una fecha y hora futuras.");
        }
        var vista = disponibilidad.consultar(dia, inicio);
        if (!vista.incidencias().isEmpty()) {
            return responder("POR_VERIFICAR", "El restaurante debe verificar la disponibilidad de este horario.");
        }
        int libres = vista.mesas().stream()
                .filter(m -> "DISPONIBLE".equals(m.estado()))
                .mapToInt(DisponibilidadMesaService.MesaVista::capacidad).sum();
        if (libres >= cantidad) {
            return responder("DISPONIBLE", "Hay capacidad para tu grupo. La mesa se asignará cuando el administrador confirme tu solicitud.");
        }
        return responder("SIN_CAPACIDAD", "No hay capacidad suficiente en este horario. Te recomendamos elegir otro.");
    }

    private ResponseEntity<Resultado> responder(String estado, String mensaje) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Resultado(estado, mensaje));
    }

    public record Resultado(String estado, String mensaje) { }
}
