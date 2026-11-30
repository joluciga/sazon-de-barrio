package com.sazondebarrio.controller;

import com.sazondebarrio.service.AsignacionMesaService;
import com.sazondebarrio.service.DisponibilidadMesaService;
import com.sazondebarrio.service.ReservaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
public class DisponibilidadMesaController {
    private final DisponibilidadMesaService servicio;
    public DisponibilidadMesaController(DisponibilidadMesaService servicio) { this.servicio = servicio; }

    @GetMapping("/admin/mesas/disponibilidad")
    public String disponibilidad(@RequestParam(name="fecha", defaultValue="") String fechaTexto,
                                 @RequestParam(name="hora", defaultValue="") String horaTexto, Model model) {
        model.addAttribute("fecha", fechaTexto.isBlank() ? LocalDate.now(ReservaService.ZONA_RESTAURANTE).toString() : fechaTexto);
        model.addAttribute("hora", horaTexto.isBlank() ? "12:00" : horaTexto);
        model.addAttribute("consultaValida", false);
        try {
            LocalDate fecha = LocalDate.parse(fechaTexto.isBlank() ? LocalDate.now(ReservaService.ZONA_RESTAURANTE).toString() : fechaTexto);
            LocalTime hora = LocalTime.parse(horaTexto.isBlank() ? "12:00" : horaTexto);
            if (fecha.getDayOfWeek() == ReservaService.DIA_CERRADO) {
                model.addAttribute("aviso", "El restaurante está cerrado los lunes. Selecciona otro día.");
                return "admin-disponibilidad";
            }
            if (hora.isBefore(ReservaService.APERTURA) || hora.isAfter(ReservaService.ULTIMA_RESERVA)) {
                model.addAttribute("aviso", "Selecciona una hora entre las 12:00 y las 20:00.");
                return "admin-disponibilidad";
            }
            var vista = servicio.consultar(fecha, hora);
            var mesas = vista.mesas();
            model.addAttribute("mesas", mesas);
            model.addAttribute("incidencias", String.join(", ", vista.incidencias()));
            model.addAttribute("total", mesas.size());
            model.addAttribute("disponibles", contar(mesas, "DISPONIBLE"));
            model.addAttribute("reservadas", contar(mesas, "RESERVADA"));
            model.addAttribute("inactivas", contar(mesas, "INACTIVA"));
            model.addAttribute("porVerificar", contar(mesas, "POR VERIFICAR"));
            model.addAttribute("capacidadLibre", mesas.stream().filter(m -> m.estado().equals("DISPONIBLE")).mapToInt(DisponibilidadMesaService.MesaVista::capacidad).sum());
            model.addAttribute("fin", hora.plusHours(AsignacionMesaService.DURACION_HORAS).format(DateTimeFormatter.ofPattern("HH:mm")));
            model.addAttribute("consultaValida", true);
        } catch (DateTimeParseException e) {
            model.addAttribute("aviso", "Introduce una fecha y una hora válidas.");
        }
        return "admin-disponibilidad";
    }
    private long contar(List<DisponibilidadMesaService.MesaVista> mesas, String estado) {
        return mesas.stream().filter(m -> m.estado().equals(estado)).count();
    }
}
