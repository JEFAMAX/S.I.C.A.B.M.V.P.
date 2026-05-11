package com.asistencia.sistema.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // 1. Orígenes permitidos (URLs de tu futuro frontend)
        config.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",   // React común
                "http://localhost:4200",   // Angular común
                "http://localhost:5173"    // Vite común (React moderno)
        ));

        // 2. Métodos HTTP que el frontend puede usar
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        // 3. Cabeceras permitidas
        config.setAllowedHeaders(Arrays.asList("*"));

        // 4. Permitir el envío de cookies de sesión (JSESSIONID) desde el frontend
        config.setAllowCredentials(true);

        // 5. Aplicar esta configuración a todas las rutas de la API
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}