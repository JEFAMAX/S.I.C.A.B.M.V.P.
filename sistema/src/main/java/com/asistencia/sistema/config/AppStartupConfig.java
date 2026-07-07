package com.asistencia.sistema.config;

import jakarta.servlet.ServletContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Paths;

@Component
public class AppStartupConfig {

    private static final Logger logger = LoggerFactory.getLogger(AppStartupConfig.class);

    @Autowired
    private ServletContext servletContext;

    @Value("${firmaperu.pdf-dir}")
    private String pdfDir;

    @Value("${firmaperu.pdf-firmados-dir}")
    private String pdfFirmadosDir;

    @EventListener(ApplicationReadyEvent.class)
    public void crearDirectorios() {
        // 1. Carpeta de PDF temporales sin firma (temp_certificados) – ruta antigua, aún por compatibilidad
        String realPath = servletContext.getRealPath("/");
        File tempDir = Paths.get(realPath, "temp_certificados").toFile();
        crearCarpeta(tempDir);

        // 2. Carpeta de PDF (general, definida en application.properties)
        File pdfDirFile = new File(pdfDir);
        crearCarpeta(pdfDirFile);

        // 3. Subcarpeta para los PDF temporales usados en la firma
        File tempCertDir = new File(pdfDirFile, "temp_certificados");
        crearCarpeta(tempCertDir);

        // 4. Carpeta de PDF firmados
        File firmadosDir = new File(pdfFirmadosDir);
        crearCarpeta(firmadosDir);
    }

    private void crearCarpeta(File carpeta) {
        if (!carpeta.exists()) {
            boolean created = carpeta.mkdirs();
            if (created) {
                logger.info("✅ Carpeta creada: " + carpeta.getAbsolutePath());
            } else {
                logger.error("❌ No se pudo crear la carpeta: " + carpeta.getAbsolutePath());
            }
        } else {
            logger.info("✅ Carpeta ya existe: " + carpeta.getAbsolutePath());
        }
    }
}