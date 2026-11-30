
package com.sazondebarrio.controller;

import com.sazondebarrio.service.UsuarioService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String mostrarRegistro() {
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(
            @RequestParam String nombre,
            @RequestParam String correo,
            @RequestParam String password,
            @RequestParam String confirmarPassword,
            Model model) {

        try {

            if (!password.equals(confirmarPassword)) {
                throw new IllegalArgumentException(
                        "Las contraseñas no coinciden.");
            }

            usuarioService.registrarCliente(
                    nombre, correo, password);

            return "redirect:/login?registrado";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

        } catch (DataIntegrityViolationException e) {

            model.addAttribute("error",
                    "No se pudo registrar la cuenta. Verifique el correo.");
        }

        model.addAttribute("nombre", nombre);
        model.addAttribute("correo", correo);

        return "registro";
    }
}
