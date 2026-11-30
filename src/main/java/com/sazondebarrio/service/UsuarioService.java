
package com.sazondebarrio.service;

import com.sazondebarrio.model.Rol;
import com.sazondebarrio.model.Usuario;
import com.sazondebarrio.repository.RolRepository;
import com.sazondebarrio.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario registrarCliente(
            String nombre,
            String correo,
            String password) {

        nombre = nombre.trim();
        correo = correo.trim().toLowerCase(Locale.ROOT);

        if (nombre.isBlank() || nombre.length() > 100) {
            throw new IllegalArgumentException(
                    "Ingrese un nombre válido.");
        }

        if (correo.isBlank() || correo.length() > 150
                || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                    "Ingrese un correo válido.");
        }

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new IllegalArgumentException(
                    "El correo ya está registrado.");
        }

        if (password.length() < 8 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 8 caracteres "
                            + "y no superar los 72 bytes.");
        }

        Rol rolCliente = rolRepository
                .findByNombre("ROLE_CLIENTE")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "El rol CLIENTE no existe."));

        Usuario usuario = new Usuario();

        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setActivo(true);
        usuario.setRol(rolCliente);

        return usuarioRepository.save(usuario);
    }
}
