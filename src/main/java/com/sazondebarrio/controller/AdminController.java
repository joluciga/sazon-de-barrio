
package com.sazondebarrio.controller;

import com.sazondebarrio.model.EstadoReserva;
import com.sazondebarrio.model.Reserva;
import com.sazondebarrio.repository.PlatoRepository;
import com.sazondebarrio.repository.UsuarioRepository;
import com.sazondebarrio.service.ReservaService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
public class AdminController {
    private static final Locale LOCALE_PANEL = Locale.forLanguageTag("es-PE");

    private final ReservaService reservaService;
    private final PlatoRepository platoRepository;
    private final UsuarioRepository usuarioRepository;

    public AdminController(
            ReservaService reservaService,
            PlatoRepository platoRepository,
            UsuarioRepository usuarioRepository) {

        this.reservaService = reservaService;
        this.platoRepository = platoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/admin/panel")
    public String panel(Model model) {

        List<Reserva> reservas = reservaService.listar();

        Map<EstadoReserva, Long> porEstado = reservas.stream()
                .collect(Collectors.groupingBy(Reserva::getEstado, Collectors.counting()));
        LocalDateTime ahora = LocalDateTime.now(ReservaService.ZONA_RESTAURANTE);
        LocalDate hoy = ahora.toLocalDate();
        List<Reserva> proximasPendientes = reservas.stream()
                .filter(r -> r.getEstado() == EstadoReserva.PENDIENTE && !r.getFecha().atTime(r.getHora()).isBefore(ahora))
                .sorted(Comparator.comparing(Reserva::getFecha).thenComparing(Reserva::getHora).thenComparing(Reserva::getId))
                .limit(4)
                .toList();
        LocalDate fin = hoy.plusDays(7);
        Map<LocalDate, Long> porDia = reservas.stream()
                .filter(r -> r.getEstado() == EstadoReserva.CONFIRMADA)
                .map(Reserva::getFecha)
                .filter(fecha -> !fecha.isBefore(hoy) && fecha.isBefore(fin))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        long maximo = porDia.values().stream().mapToLong(Long::longValue).max().orElse(0);
        long paso = Math.max(1, (maximo + 2) / 3);
        long techo = paso * 3;
        List<ColumnaDia> semana = hoy.datesUntil(fin)
                .map(dia -> {
                    long cantidad = porDia.getOrDefault(dia, 0L);
                    String nombreDia = dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, LOCALE_PANEL);
                    return new ColumnaDia(dia, nombreDia.replace(".", ""), cantidad, porcentajeExacto(cantidad, techo));
                })
                .toList();
        List<EstadoPanel> estados = List.of(
                estadoPanel(EstadoReserva.PENDIENTE, "Pendientes", "pendiente", porEstado, reservas.size()),
                estadoPanel(EstadoReserva.CONFIRMADA, "Confirmadas", "confirmada", porEstado, reservas.size()),
                estadoPanel(EstadoReserva.CANCELADA, "Canceladas", "cancelada", porEstado, reservas.size()),
                estadoPanel(EstadoReserva.FINALIZADA, "Finalizadas", "finalizada", porEstado, reservas.size()));

        model.addAttribute("totalReservas", reservas.size());
        model.addAttribute("pendientes", porEstado.getOrDefault(EstadoReserva.PENDIENTE, 0L));
        model.addAttribute("estadosReserva", estados);
        model.addAttribute("anilloReservas", calcularAnillo(estados, reservas.size()));
        model.addAttribute("semanaReservas", semana);
        model.addAttribute("escalaSemana", List.of(techo, 2 * paso, paso, 0));
        model.addAttribute("confirmadasSemana", semana.stream().mapToLong(ColumnaDia::cantidad).sum());
        model.addAttribute("proximasPendientes", proximasPendientes);
        model.addAttribute("hoy", hoy);

        model.addAttribute("totalPlatos", platoRepository.count());
        model.addAttribute("totalUsuarios", usuarioRepository.count());

        return "admin-panel";
    }

    private EstadoPanel estadoPanel(EstadoReserva estado, String etiqueta, String tono,
                                    Map<EstadoReserva, Long> porEstado, int total) {
        long cantidad = porEstado.getOrDefault(estado, 0L);
        long porcentaje = total == 0 ? 0 : Math.round(cantidad * 100.0 / total);
        return new EstadoPanel(estado, etiqueta, tono, cantidad, porcentaje);
    }

    private String calcularAnillo(List<EstadoPanel> estados, int total) {
        if (total == 0) {
            return "var(--panel-pista)";
        }
        List<String> tramos = new ArrayList<>();
        long acumulado = 0;
        for (EstadoPanel estado : estados) {
            if (estado.cantidad() == 0) {
                continue;
            }
            String color = "var(--panel-" + estado.tono() + ")";
            if (estado.cantidad() == total) {
                return color;
            }
            String inicio = porcentajeExacto(acumulado, total);
            acumulado += estado.cantidad();
            tramos.add(color + " " + inicio + " " + porcentajeExacto(acumulado, total));
        }
        return "conic-gradient(" + String.join(", ", tramos) + ")";
    }

    private String porcentajeExacto(long cantidad, long total) {
        return String.format(Locale.ROOT, "%.4f%%", cantidad * 100.0 / total);
    }

    public record EstadoPanel(EstadoReserva estado, String etiqueta, String tono, long cantidad, long porcentaje) { }

    public record ColumnaDia(LocalDate fecha, String nombreDia, long cantidad, String altura) { }
}
