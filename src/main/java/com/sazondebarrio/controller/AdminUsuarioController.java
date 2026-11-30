package com.sazondebarrio.controller;

import com.sazondebarrio.service.AdminUsuarioService;
import com.sazondebarrio.service.AdminUsuarioService.Cuenta;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {
    private final AdminUsuarioService servicio;
    private static final String REDIRIGIR = "redirect:/admin/usuarios";

    public AdminUsuarioController(AdminUsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(Model model, Principal principal) {
        List<Cuenta> cuentas = servicio.listar(principal.getName());
        model.addAttribute("usuarios", cuentas);
        model.addAttribute("total", cuentas.size());
        model.addAttribute("administradores", cuentas.stream().filter(u -> "ROLE_ADMIN".equals(u.rol())).count());
        model.addAttribute("clientes", cuentas.stream().filter(u -> "ROLE_CLIENTE".equals(u.rol())).count());
        model.addAttribute("inactivos", cuentas.stream().filter(u -> !u.activo()).count());
        return "admin-usuarios";
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable("id") Long id, @RequestParam("activo") boolean activo,
                         Principal principal, RedirectAttributes flash) {
        try {
            servicio.cambiarEstado(id, activo, principal.getName());
            flash.addFlashAttribute("exito", activo ? "Cuenta activada correctamente." : "Cuenta desactivada correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR;
    }

    @PostMapping("/{id}/rol")
    public String rol(@PathVariable("id") Long id, @RequestParam("rol") String rol,
                      Principal principal, RedirectAttributes flash) {
        try {
            servicio.cambiarRol(id, rol, principal.getName());
            flash.addFlashAttribute("exito", "Rol actualizado correctamente.");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return REDIRIGIR;
    }
}
