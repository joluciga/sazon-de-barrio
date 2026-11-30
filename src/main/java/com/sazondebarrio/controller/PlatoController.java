package com.sazondebarrio.controller;

import com.sazondebarrio.model.Plato;
import com.sazondebarrio.service.CategoriaService;
import com.sazondebarrio.service.ImagenesPlato;
import com.sazondebarrio.service.PlatoService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/platos")
public class PlatoController {
    private static final String REDIRIGIR = "redirect:/admin/platos";
    private final PlatoService platoService;
    private final CategoriaService categoriaService;
    private final ImagenesPlato imagenes;

    public PlatoController(PlatoService platoService, CategoriaService categoriaService, ImagenesPlato imagenes) {
        this.platoService = platoService;
        this.categoriaService = categoriaService;
        this.imagenes = imagenes;
    }

    @GetMapping
    public String listar(Model model) {
        List<Plato> platos = platoService.listar();
        long disponibles = platos.stream().filter(Plato::isDisponible).count();
        model.addAttribute("platos", platos);
        model.addAttribute("categorias", categoriaService.listar());
        model.addAttribute("imagenes", imagenes.listar());
        model.addAttribute("disponibles", disponibles);
        model.addAttribute("noDisponibles", platos.size() - disponibles);
        return "admin-platos";
    }

    @PostMapping("/registrar")
    public String registrar(@RequestParam("nombre") String nombre,
                            @RequestParam("descripcion") String descripcion,
                            @RequestParam("precio") String precio,
                            @RequestParam("categoriaId") Long categoriaId,
                            @RequestParam(name = "destacado", defaultValue = "false") boolean destacado,
                            @RequestParam(name = "disponible", defaultValue = "false") boolean disponible,
                            @RequestParam(name = "imagen", defaultValue = "") String imagen,
                            RedirectAttributes flash) {
        try {
            platoService.registrar(nombre, descripcion, precio, categoriaId, destacado, disponible, imagen);
            flash.addFlashAttribute("exito", "Plato registrado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se pudo registrar el plato. Comprueba el nombre y la categoría.");
        }
        return REDIRIGIR;
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id,
                         @RequestParam("nombre") String nombre,
                         @RequestParam("descripcion") String descripcion,
                         @RequestParam("precio") String precio,
                         @RequestParam("categoriaId") Long categoriaId,
                         @RequestParam(name = "destacado", defaultValue = "false") boolean destacado,
                         @RequestParam(name = "disponible", defaultValue = "false") boolean disponible,
                         @RequestParam(name = "imagen", defaultValue = "") String imagen,
                         RedirectAttributes flash) {
        try {
            platoService.actualizar(id, nombre, descripcion, precio, categoriaId, destacado, disponible, imagen);
            flash.addFlashAttribute("exito", "Plato actualizado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se pudo actualizar el plato. Comprueba el nombre y la categoría.");
        }
        return REDIRIGIR;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id, RedirectAttributes flash) {
        try {
            platoService.eliminar(id);
            flash.addFlashAttribute("exito", "Plato eliminado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se puede eliminar este plato porque tiene registros asociados.");
        }
        return REDIRIGIR;
    }
}
