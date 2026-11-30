package com.sazondebarrio.controller;

import com.sazondebarrio.model.Plato;
import com.sazondebarrio.service.ImagenesPlato;
import com.sazondebarrio.service.MenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/** Páginas informativas del sitio: inicio, nosotros y contacto. */
@Controller
public class PaginaController {

    private final MenuService menuService;
    private final ImagenesPlato imagenes;

    public PaginaController(MenuService menuService, ImagenesPlato imagenes) {
        this.menuService = menuService;
        this.imagenes = imagenes;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        List<Plato> destacados = menuService.listarDestacados();
        model.addAttribute("destacados", destacados);
        model.addAttribute("principal", destacados.stream().filter(plato -> imagenes.existe(plato.getImagen()))
                .findFirst().orElse(null));
        return "index";
    }

    @GetMapping("/nosotros")
    public String nosotros() {
        return "nosotros";
    }

    @GetMapping("/contacto")
    public String contacto() {
        return "contacto";
    }
}
