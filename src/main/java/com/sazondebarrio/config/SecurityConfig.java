package com.sazondebarrio.config;

import com.sazondebarrio.repository.UsuarioRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UsuarioRepository usuarioRepository)
            throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/nosotros", "/menu", "/contacto", "/login", "/registro",
                                "/css/**", "/js/**", "/img/**", "/images/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/reservas", "/reservas/disponibilidad", "/mis-reservas", "/mis-reservas/**")
                                .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers("/admin/**", "/reservas/**").hasRole("ADMIN")
                        .anyRequest().permitAll())
                .formLogin(form -> form.loginPage("/login").usernameParameter("correo")
                        .passwordParameter("password").defaultSuccessUrl("/")
                        .failureUrl("/login?error").permitAll())
                .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID").permitAll())
                .addFilterBefore(new ValidarSesionUsuarioFilter(usuarioRepository), AuthorizationFilter.class);
        // CSRF permanece habilitado.
        return http.build();
    }
}
