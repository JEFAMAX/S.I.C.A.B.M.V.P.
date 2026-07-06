package com.asistencia.sistema.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${firmaperu.pdf-firmados-dir}")
    private String pdfFirmadosDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Carpeta de PDF firmados (definida en application.properties)
        String firmadosPath = Paths.get(pdfFirmadosDir)
                .toAbsolutePath()
                .toUri()
                .toString();
        registry.addResourceHandler("/pdf_firmados/**")
                .addResourceLocations(firmadosPath);
    }
}