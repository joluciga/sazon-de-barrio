
package com.sazondebarrio.config;

import com.sazondebarrio.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class ValidarSesionUsuarioFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarios;

    public ValidarSesionUsuarioFilter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String ruta = request.getServletPath();

        return ruta.startsWith("/css/")
                || ruta.startsWith("/js/")
                || ruta.startsWith("/img/")
                || ruta.startsWith("/images/")
                || ruta.equals("/favicon.ico")
                || ruta.equals("/error");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        Authentication auth = SecurityContextHolder
                .getContext().getAuthentication();

        if (auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)) {

            boolean vigente = usuarios.findByCorreo(auth.getName())
                    .filter(u -> u.isActivo())
                    .filter(u -> auth.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority()
                                    .equals(u.getRol().getNombre())))
                    .isPresent();

            if (!vigente) {

                new SecurityContextLogoutHandler()
                        .logout(request, response, auth);

                response.sendRedirect(
                        request.getContextPath() + "/login?error");

                return;
            }
        }

        chain.doFilter(request, response);
    }
}
