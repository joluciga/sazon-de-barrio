package com.sazondebarrio.controller;

import com.sazondebarrio.model.Mesa;
import com.sazondebarrio.service.MesaService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/mesas")
public class MesaController {
    private static final String REDIRIGIR = "redirect:/admin/mesas";
    private final MesaService mesaService;

    public MesaController(MesaService mesaService) {
        this.mesaService = mesaService;
    }

    @GetMapping
    public String listar(Model model) {
        List<Mesa> mesas = mesaService.listar();
        Map<Long, Long> asignaciones = new HashMap<>();
        for (Mesa mesa : mesas) {
            asignaciones.put(mesa.getId(), mesaService.contarAsignaciones(mesa.getId()));
        }
        model.addAttribute("mesas", mesas);
        model.addAttribute("asignaciones", asignaciones);
        model.addAttribute("totalMesas", mesas.size());
        model.addAttribute("mesasActivas", mesas.stream().filter(Mesa::isActiva).count());
        model.addAttribute("capacidadActiva", mesas.stream().filter(Mesa::isActiva).mapToInt(Mesa::getCapacidad).sum());
        return "admin-mesas";
    }

    @PostMapping("/registrar")
    public String registrar(@RequestParam("numero") int numero,
                            @RequestParam("capacidad") int capacidad,
                            RedirectAttributes flash) {
        return ejecutar(() -> mesaService.registrar(numero, capacidad),
                "Mesa registrada correctamente.", flash);
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id,
                         @RequestParam("capacidad") int capacidad,
                         @RequestParam("activa") boolean activa,
                         RedirectAttributes flash) {
        return ejecutar(() -> mesaService.actualizar(id, capacidad, activa),
                "Mesa actualizada correctamente.", flash);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id, RedirectAttributes flash) {
        return ejecutar(() -> mesaService.eliminar(id),
                "Mesa eliminada correctamente.", flash);
    }

    private String ejecutar(Runnable operacion, String mensaje, RedirectAttributes flash) {
        try {
            operacion.run();
            flash.addFlashAttribute("exito", mensaje);
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se pudo realizar el cambio. Comprueba el número y las asignaciones de la mesa.");
        }
        return REDIRIGIR;
    }
}
