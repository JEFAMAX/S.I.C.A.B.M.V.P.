package com.asistencia.sistema.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.web.servlet.ServletComponentScan;

@Configuration
@EnableMethodSecurity
@ServletComponentScan
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // 1. Recursos estáticos (CSS, JS, imágenes) – acceso libre
                        .requestMatchers("/css/**", "/js/**", "/img/**").permitAll()

                        // 2. Páginas públicas (login, registro, recuperación, cambiar contraseña)
                        .requestMatchers("/", "/index.html", "/paginas/publico/**").permitAll()

                        // 3. Endpoints públicos del backend
                        .requestMatchers(
                                "/api/login",
                                "/api/registro",
                                "/api/recuperar",
                                "/api/estado-solicitud/**",
                                "/api/cambiar-password",
                                // --- FIX 2026-07-09: flujo de 2FA usa setupToken/preToken propio,
                                // no sesión de Spring Security, por eso deben ser públicos aquí.
                                "/api/configurar-2fa",
                                "/api/confirmar-2fa-setup",
                                "/api/verificar-2fa"
                        ).permitAll()

                        // 4. Rutas públicas para Firma Perú (llamadas por el servicio externo, sin sesión)
                        .requestMatchers(
                                "/temp_certificados/**",
                                "/pdf_firmados/**",
                                "/api/firmaperu/param",
                                "/api/firmaperu/upload/**",
                                "/api/firmaperu/descargar-temp/**"
                        ).permitAll()

                        // 4b. Rutas de Firma Perú que SÍ requieren sesión (las inicia el propio RRHH desde el navegador)
                        .requestMatchers(
                                "/api/firmaperu/iniciar/**",
                                "/api/firmaperu/descargar/**"
                        ).hasRole("RRHH")

                        // 5. Páginas exclusivas por rol
                        .requestMatchers("/paginas/admin/**").hasRole("ADMIN")
                        .requestMatchers("/paginas/rrhh/**").hasRole("RRHH")
                        .requestMatchers("/paginas/operador/**").hasRole("OPERADOR")
                        .requestMatchers("/paginas/jefe-oficina/**").hasRole("JEFE")
                        .requestMatchers("/paginas/practicante/**").hasRole("PRACTICANTE")

                        // 6. Encuesta común (cualquier rol autenticado)
                        .requestMatchers("/paginas/encuesta.html").authenticated()

                        // 7. Endpoints de administración (solo ADMIN)
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 8. Endpoints de RRHH
                        .requestMatchers("/api/rrhh/**").hasRole("RRHH")

                        // 9. Cualquier otra petición requiere autenticación
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.ALWAYS));

        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}