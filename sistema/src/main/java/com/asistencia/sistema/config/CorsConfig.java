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

        // Permitir todos los orígenes para Firma Perú (plugin local en localhost:XXXX)
        config.setAllowedOriginPatterns(Arrays.asList(
                "http://localhost:*",
                "http://127.0.0.1:*",
                "http://192.168.1.10:9080",
                "https://apps.firmaperu.gob.pe"
        ));

        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);

        // Exponer headers si es necesario
        config.setExposedHeaders(Arrays.asList("Content-Type", "Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/firmaperu/**", config); // Solo para rutas de firma
        source.registerCorsConfiguration("/temp_certificados/**", config); // Para descarga de PDF

        // Para el resto de la API: config estricta, sin comodines de localhost
        CorsConfiguration configEstricta = new CorsConfiguration();
        configEstricta.setAllowedOrigins(Arrays.asList("http://192.168.1.10:9080"));
        configEstricta.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configEstricta.setAllowedHeaders(Arrays.asList("*"));
        configEstricta.setAllowCredentials(true);
        source.registerCorsConfiguration("/**", configEstricta);

        return new CorsFilter(source);
    }
}