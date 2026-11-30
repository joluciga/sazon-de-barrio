package com.sazondebarrio.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class AdministradorInicial implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final Environment entorno;

    public AdministradorInicial(JdbcTemplate jdbc, PasswordEncoder encoder, Environment entorno) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.entorno = entorno;
    }

    @Override
    public void run(ApplicationArguments args) {
        String correo = entorno.getProperty("SAZON_ADMIN_EMAIL", "").strip().toLowerCase(Locale.ROOT);
        String clave = entorno.getProperty("SAZON_ADMIN_PASSWORD", "");
        if (correo.isEmpty() && clave.isEmpty()) {
            return;
        }
        if (correo.length() > 150 || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || clave.isBlank() || clave.length() < 8 || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configura SAZON_ADMIN_EMAIL y SAZON_ADMIN_PASSWORD con valores válidos.");
        }
        jdbc.update("""
                INSERT INTO usuario (nombre, correo, password, activo, rol_id)
                SELECT 'Administrador', ?, ?, TRUE, rol.id
                FROM rol
                WHERE rol.nombre = 'ROLE_ADMIN'
                  AND NOT EXISTS (SELECT 1 FROM usuario WHERE rol_id = rol.id AND activo = TRUE)
                  AND NOT EXISTS (SELECT 1 FROM usuario WHERE correo = ?)
                ON DUPLICATE KEY UPDATE usuario.id = usuario.id
                """, correo, encoder.encode(clave), correo);
    }
}
