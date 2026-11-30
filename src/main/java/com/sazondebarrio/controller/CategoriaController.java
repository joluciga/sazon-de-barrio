
package com.sazondebarrio.controller;

import com.sazondebarrio.model.Categoria;
import com.sazondebarrio.service.CategoriaService;
import com.sazondebarrio.repository.PlatoRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/categorias")
public class CategoriaController {

    private static final String REDIRIGIR =
            "redirect:/admin/categorias";

    private final CategoriaService categoriaService;
    private final PlatoRepository platoRepository;

    public CategoriaController(
            CategoriaService categoriaService,
            PlatoRepository platoRepository) {

        this.categoriaService = categoriaService;
        this.platoRepository = platoRepository;
    }

    // LISTAR

    @GetMapping
    public String listar(Model model) {

        List<Categoria> categorias =
                categoriaService.listar();

        Map<Long, Long> cantidades = new HashMap<>();

        for (Categoria categoria : categorias) {

            cantidades.put(
                    categoria.getId(),
                    categoriaService.contarPlatos(categoria.getId())
            );
        }

        model.addAttribute("categorias", categorias);
        model.addAttribute("cantidades", cantidades);

        model.addAttribute("totalPlatos",
                platoRepository.count());

        return "admin-categorias";
    }

    // REGISTRAR

    @PostMapping("/registrar")
    public String registrar(
            @RequestParam("etiqueta") String etiqueta,
            RedirectAttributes flash) {

        try {

            categoriaService.registrar(etiqueta);

            flash.addFlashAttribute("exito",
                    "Categoría registrada correctamente.");

        } catch (IllegalArgumentException e) {

            flash.addFlashAttribute("error", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            flash.addFlashAttribute("error",
                    "No se pudo registrar la categoría. Inténtalo nuevamente.");
        }

        return REDIRIGIR;
    }

    // EDITAR

    @PostMapping("/{id}/editar")
    public String editar(
            @PathVariable Long id,
            @RequestParam("etiqueta") String etiqueta,
            RedirectAttributes flash) {

        try {

            categoriaService.actualizar(id, etiqueta);

            flash.addFlashAttribute("exito",
                    "Categoría actualizada correctamente.");

        } catch (IllegalArgumentException e) {

            flash.addFlashAttribute("error", e.getMessage());
        }

        return REDIRIGIR;
    }

    // ELIMINAR

    @PostMapping("/{id}/eliminar")
    public String eliminar(
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {

            categoriaService.eliminar(id);

            flash.addFlashAttribute("exito",
                    "Categoría eliminada correctamente.");

        } catch (IllegalArgumentException e) {

            flash.addFlashAttribute("error", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            flash.addFlashAttribute("error",
                    "No se puede eliminar una categoría con platos asociados.");
        }

        return REDIRIGIR;
    }
}
