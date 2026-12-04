package com.sazondebarrio.controller;

import com.sazondebarrio.exception.ReservaNoEncontradaException;
import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.model.EstadoReserva;
import com.sazondebarrio.model.FiltroReservas;
import com.sazondebarrio.service.ConsultaReservas;
import com.sazondebarrio.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class ReservaController {
    private static final String REDIRIGIR_LISTA = "redirect:/reservas/lista";
    private final ReservaService reservaService;
    private final ConsultaReservas consultaReservas;

    public ReservaController(ReservaService reservaService, ConsultaReservas consultaReservas) {
        this.reservaService = reservaService;
        this.consultaReservas = consultaReservas;
    }

    @InitBinder("reserva")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "telefono", "fecha", "hora", "personas", "comentarios");
    }

    @GetMapping("/reservas")
    public String formulario(Model model) {
        if (!model.containsAttribute("reserva")) {
            model.addAttribute("reserva", new Reserva());
        }
        model.addAttribute("hoy", LocalDate.now(ReservaService.ZONA_RESTAURANTE));
        return "reservas";
    }

    @PostMapping("/reservas")
    public String registrar(@Valid @ModelAttribute("reserva") Reserva reserva,
                            BindingResult resultado, Model model,
                            RedirectAttributes flash, Principal principal) {
        aplicarReglasDeNegocio(reserva, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("hoy", LocalDate.now(ReservaService.ZONA_RESTAURANTE));
            return "reservas";
        }
        Reserva guardada = reservaService.guardar(reserva, principal.getName());
        flash.addFlashAttribute("solicitudRegistrada", guardada);
        return "redirect:/reservas";
    }

    @GetMapping("/reservas/lista")
    public String lista(@Valid @ModelAttribute("filtro") FiltroReservas filtro, BindingResult resultado, Model model) {
        validarRango(filtro, resultado);
        boolean filtrosValidos = !resultado.hasErrors();
        model.addAttribute("estados", EstadoReserva.values());
        model.addAttribute("filtrosValidos", filtrosValidos);
        model.addAttribute("reservas", filtrosValidos ? consultaReservas.buscar(filtro) : List.of());
        model.addAttribute("mesasAsignadas", filtrosValidos ? reservaService.listarAsignaciones() : Map.of());
        return "reservas-lista";
    }

    @GetMapping("/reservas/lista.csv")
    public ResponseEntity<byte[]> exportar(@Valid @ModelAttribute("filtro") FiltroReservas filtro,
                                            BindingResult resultado) {
        validarRango(filtro, resultado);
        if (resultado.hasErrors()) {
            return ResponseEntity.badRequest().build();
        }
        String csv = ReporteReservasCsv.generar(consultaReservas.buscar(filtro), reservaService.listarAsignaciones());
        String archivo = "reservas-" + LocalDate.now(ReservaService.ZONA_RESTAURANTE) + ".csv";
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(archivo).build().toString())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    private void validarRango(FiltroReservas filtro, BindingResult resultado) {
        if (!resultado.hasErrors() && !filtro.rangoValido()) {
            resultado.rejectValue("hasta", "filtro.rango", "La fecha final debe ser igual o posterior a la inicial.");
        }
    }

    @GetMapping("/mis-reservas")
    public String misReservas(Model model, Principal principal) {
        List<Reserva> reservas = reservaService.listarPorUsuario(principal.getName());
        LocalDateTime ahora = LocalDateTime.now(ReservaService.ZONA_RESTAURANTE);
        Map<Boolean, List<Reserva>> porActividad = reservas.stream()
                .collect(Collectors.partitioningBy(r -> r.getEstado() == EstadoReserva.CONFIRMADA
                        || (r.getEstado() == EstadoReserva.PENDIENTE && !r.getFecha().atTime(r.getHora()).isBefore(ahora))));
        List<Reserva> historial = porActividad.get(false).stream()
                .sorted(Comparator.comparing(Reserva::getFecha).thenComparing(Reserva::getHora).reversed())
                .toList();
        model.addAttribute("activas", porActividad.get(true));
        model.addAttribute("historial", historial);
        return "mis-reservas";
    }

    @GetMapping("/reservas/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes flash) {
        try {
            Reserva reserva = reservaService.buscarPorId(id);
            if (reserva.getEstado() == EstadoReserva.CANCELADA || reservaService.esFinalizada(reserva)) {
                flash.addFlashAttribute("error", "No se puede editar una reserva cancelada o finalizada.");
                return REDIRIGIR_LISTA;
            }
            model.addAttribute("reserva", reserva);
            model.addAttribute("hoy", LocalDate.now(ReservaService.ZONA_RESTAURANTE));
            return "reservas-editar";
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return REDIRIGIR_LISTA;
        }
    }

    @PostMapping("/reservas/{id}/editar")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("reserva") Reserva reserva,
                             BindingResult resultado, Model model, RedirectAttributes flash) {
        try {
            Reserva existente = reservaService.buscarPorId(id);
            if (existente.getEstado() == EstadoReserva.CANCELADA || reservaService.esFinalizada(existente)) {
                flash.addFlashAttribute("error", "No se puede editar una reserva cancelada o finalizada.");
                return REDIRIGIR_LISTA;
            }
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return REDIRIGIR_LISTA;
        }
        reserva.setId(id);
        aplicarReglasDeNegocio(reserva, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("hoy", LocalDate.now(ReservaService.ZONA_RESTAURANTE));
            return "reservas-editar";
        }
        try {
            reservaService.actualizar(id, reserva);
            flash.addFlashAttribute("exito", "Reserva N.º " + id + " actualizada correctamente.");
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR_LISTA;
    }

    @PostMapping("/reservas/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            reservaService.eliminar(id);
            flash.addFlashAttribute("exito", "Reserva eliminada correctamente.");
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR_LISTA;
    }

    @PostMapping("/mis-reservas/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        reservaService.cancelarPropia(id, principal.getName());
        flash.addFlashAttribute("exito", "Tu reserva fue cancelada correctamente.");
        return "redirect:/mis-reservas";
    }

    @PostMapping("/reservas/{id}/confirmar")
    public String confirmar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            reservaService.confirmar(id);
            flash.addFlashAttribute("exito", "Reserva confirmada y mesas asignadas correctamente.");
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR_LISTA;
    }

    @PostMapping("/reservas/{id}/cancelar")
    public String cancelarAdmin(@PathVariable Long id, RedirectAttributes flash) {
        try {
            reservaService.cancelarAdmin(id);
            flash.addFlashAttribute("exito", "Reserva cancelada correctamente.");
        } catch (ReservaNoEncontradaException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (IllegalStateException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR_LISTA;
    }

    private void aplicarReglasDeNegocio(Reserva reserva, BindingResult resultado) {
        if (reserva.getFecha() != null && reservaService.esDiaCerrado(reserva.getFecha())) {
            resultado.rejectValue("fecha", "dia.cerrado", "Los lunes el local está cerrado. Elige otro día.");
        }
        if (reserva.getHora() != null && reservaService.estaFueraDeHorario(reserva.getHora())) {
            resultado.rejectValue("hora", "hora.invalida", "Atendemos reservas de 12:00 a 20:00.");
        }
        if (reserva.getFecha() != null && reserva.getHora() != null
                && !resultado.hasFieldErrors("fecha") && !resultado.hasFieldErrors("hora")
                && reservaService.yaPaso(reserva.getFecha(), reserva.getHora())) {
            resultado.rejectValue("hora", "hora.pasada", "Esa hora ya pasó. Elige una hora posterior.");
        }
    }
}
