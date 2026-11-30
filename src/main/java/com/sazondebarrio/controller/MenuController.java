package com.sazondebarrio.controller;

import com.sazondebarrio.service.MenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Muestra la carta organizada por categorías. */
@Controller
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/menu")
    public String menu(Model model) {
        model.addAttribute("platosPorCategoria", menuService.listarPorCategoria());
        return "menu";
    }
}
