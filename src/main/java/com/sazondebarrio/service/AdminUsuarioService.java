package com.sazondebarrio.service;

import com.sazondebarrio.model.Rol;
import com.sazondebarrio.model.Usuario;
import com.sazondebarrio.repository.RolRepository;
import com.sazondebarrio.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUsuarioService {
    private static final String ADMIN = "ROLE_ADMIN";
    private static final String CLIENTE = "ROLE_CLIENTE";
    private final UsuarioRepository usuarios;
    private final RolRepository roles;

    public AdminUsuarioService(UsuarioRepository usuarios, RolRepository roles) {
        this.usuarios = usuarios;
        this.roles = roles;
    }

    // DTO: no incluye el hash de la contraseña.
    public record Cuenta(Long id, String nombre, String correo, String rol,
                         boolean activo, boolean propia) { }

    @Transactional(readOnly = true)
    public List<Cuenta> listar(String correoAdmin) {
        return usuarios.findAllByOrderByIdAsc().stream()
                .map(u -> new Cuenta(u.getId(), u.getNombre(), u.getCorreo(),
                        u.getRol().getNombre(), u.isActivo(),
                        u.getCorreo().equalsIgnoreCase(correoAdmin)))
                .toList();
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo, String correoAdmin) {
        List<Usuario> cuentas = usuarios.findAllForUpdate();
        Usuario objetivo = objetivoAutorizado(cuentas, id, correoAdmin);
        if (!activo && objetivo.isActivo() && esAdmin(objetivo)) {
            comprobarOtroAdmin(cuentas, id);
        }
        objetivo.setActivo(activo);
        usuarios.save(objetivo);
    }

    @Transactional
    public void cambiarRol(Long id, String nuevoRol, String correoAdmin) {
        if (!ADMIN.equals(nuevoRol) && !CLIENTE.equals(nuevoRol)) {
            throw new IllegalArgumentException("El rol seleccionado no es válido.");
        }
        List<Usuario> cuentas = usuarios.findAllForUpdate();
        Usuario objetivo = objetivoAutorizado(cuentas, id, correoAdmin);
        if (objetivo.isActivo() && esAdmin(objetivo) && !ADMIN.equals(nuevoRol)) {
            comprobarOtroAdmin(cuentas, id);
        }
        Rol rol = roles.findByNombre(nuevoRol)
                .orElseThrow(() -> new IllegalArgumentException("El rol no existe."));
        objetivo.setRol(rol);
        usuarios.save(objetivo);
    }

    private Usuario objetivoAutorizado(List<Usuario> cuentas, Long id, String correoAdmin) {
        Usuario actor = cuentas.stream()
                .filter(u -> u.getCorreo().equalsIgnoreCase(correoAdmin))
                .filter(u -> u.isActivo() && esAdmin(u))
                .findFirst().orElseThrow(() -> new AccessDeniedException("Acceso denegado."));
        if (actor.getId().equals(id)) {
            throw new IllegalArgumentException("No puedes cambiar el estado ni el rol de tu propia cuenta.");
        }
        return cuentas.stream().filter(u -> u.getId().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe."));
    }

    private void comprobarOtroAdmin(List<Usuario> cuentas, Long id) {
        boolean existe = cuentas.stream().anyMatch(u -> !u.getId().equals(id)
                && u.isActivo() && esAdmin(u));
        if (!existe) {
            throw new IllegalArgumentException("Debe permanecer al menos un administrador activo.");
        }
    }

    private boolean esAdmin(Usuario u) {
        return ADMIN.equals(u.getRol().getNombre());
    }
}
