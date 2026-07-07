package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.CertificadosEmitidos;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.CertificadosEmitidosRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import com.asistencia.sistema.service.EmailService;
import com.asistencia.sistema.service.FirmaPeruTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/firmaperu")
public class FirmaPeruController {

    @Autowired
    private FirmaPeruTokenService tokenService;

    @Autowired
    private CertificadosEmitidosRepository certificadosEmitidosRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EmailService emailService;

    @Value("${firmaperu.base-url}")
    private String appBaseUrl;

    @Value("${firmaperu.pdf-dir}")
    private String pdfDir;

    @Value("${firmaperu.pdf-firmados-dir}")
    private String pdfFirmadosDir;

    @Value("${app.public-base-url}")
    private String sicabBaseUrl;

    private final Map<String, Long> tokenMap = new java.util.concurrent.ConcurrentHashMap<>();

    // Token de correlación válido durante toda la sesión de firma (protege upload/descargar-temp)
    private final Map<Long, DocToken> docTokenMap = new java.util.concurrent.ConcurrentHashMap<>();

    private static class DocToken {
        final String valor;
        final java.time.Instant expiracion;
        DocToken(String valor, java.time.Instant expiracion) {
            this.valor = valor;
            this.expiracion = expiracion;
        }
        boolean esValido(String candidato) {
            return valor.equals(candidato) && java.time.Instant.now().isBefore(expiracion);
        }
    }

    @PostMapping("/iniciar/{emisionId}")
    public ResponseEntity<Map<String, String>> iniciarFirma(@PathVariable Long emisionId) {
        String token = UUID.randomUUID().toString();
        tokenMap.put(token, emisionId);

        // Token de sesión de firma, válido 30 minutos, para proteger upload/descargar-temp
        String docToken = UUID.randomUUID().toString();
        docTokenMap.put(emisionId, new DocToken(docToken, java.time.Instant.now().plusSeconds(1800)));

        Map<String, String> response = Map.of("token", token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/param")
    public ResponseEntity<String> obtenerParametros(@RequestParam("param_token") String paramToken) {
        try {
            Long emisionId = tokenMap.remove(paramToken);
            if (emisionId == null) {
                return ResponseEntity.badRequest().body("Token inválido o expirado");
            }

            CertificadosEmitidos emision = certificadosEmitidosRepository.findById(emisionId).orElse(null);
            if (emision == null) {
                return ResponseEntity.badRequest().body("Emisión no encontrada");
            }

            DocToken docToken = docTokenMap.get(emisionId);
            if (docToken == null || java.time.Instant.now().isAfter(docToken.expiracion)) {
                return ResponseEntity.badRequest().body("Sesión de firma expirada. Vuelva a iniciar el proceso.");
            }

            String jwt = tokenService.obtenerToken();

            String json = "{"
                    + "\"signatureFormat\":\"PAdES\","
                    + "\"signatureLevel\":\"B\","
                    + "\"signaturePackaging\":\"enveloped\","
                    + "\"documentToSign\":\"" + sicabBaseUrl + "/api/firmaperu/descargar-temp/" + emisionId + "?token=" + docToken.valor + "\","
                    + "\"certificateFilter\":\".*\","
                    + "\"webTsa\":\"\","
                    + "\"userTsa\":\"\","
                    + "\"passwordTsa\":\"\","
                    + "\"theme\":\"claro\","
                    + "\"visiblePosition\":true,"
                    + "\"contactInfo\":\"\","
                    + "\"signatureReason\":\"Soy el autor de este documento\","
                    + "\"bachtOperation\":false,"
                    + "\"oneByOne\":true,"
                    + "\"signatureStyle\":1,"
                    + "\"imageToStamp\":\"" + sicabBaseUrl + "/img/logo.png\","
                    + "\"stampTextSize\":14,"
                    + "\"stampWordWrap\":37,"
                    + "\"stampPage\":1,"
                    + "\"positionx\":215,"
                    + "\"positiony\":513,"
                    + "\"uploadDocumentSigned\":\"" + sicabBaseUrl + "/api/firmaperu/upload/" + emisionId + "?token=" + docToken.valor + "\","
                    + "\"certificationSignature\":false,"
                    + "\"token\":\"" + jwt + "\""
                    + "}";

            String base64 = Base64.getEncoder().encodeToString(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return ResponseEntity.ok(base64);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/descargar-temp/{emisionId}")
    public ResponseEntity<byte[]> descargarPdfTemporal(@PathVariable Long emisionId,
                                                       @RequestParam("token") String token) {
        DocToken docToken = docTokenMap.get(emisionId);
        if (docToken == null || !docToken.esValido(token)) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).build();
        }

        CertificadosEmitidos emision = certificadosEmitidosRepository.findById(emisionId).orElse(null);
        if (emision == null) {
            return ResponseEntity.notFound().build();
        }
        String dni = emision.getPracticante().getDni();
        String nombreArchivo = "temp_" + dni + "_" + emision.getId() + ".pdf";

        // Usar la misma ruta absoluta que en emitirCertificado
        File carpetaTemp = new File(pdfDir, "temp_certificados");
        File archivo = new File(carpetaTemp, nombreArchivo);
        if (!archivo.exists()) {
            return ResponseEntity.notFound().build();
        }
        try {
            byte[] bytes = Files.readAllBytes(archivo.toPath());
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .body(bytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/upload/{emisionId}")
    public ResponseEntity<String> uploadPdfFirmado(@PathVariable Long emisionId,
                                                   @RequestParam("token") String token,
                                                   HttpServletRequest request) {
        try {
            DocToken docToken = docTokenMap.get(emisionId);
            if (docToken == null || !docToken.esValido(token)) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).body("Token inválido o expirado");
            }

            CertificadosEmitidos emision = certificadosEmitidosRepository.findById(emisionId).orElse(null);
            if (emision == null) {
                return ResponseEntity.badRequest().body("Emisión no encontrada");
            }

            Part filePart = null;
            for (Part part : request.getParts()) {
                if (part.getSize() > 0) {
                    filePart = part;
                    break;
                }
            }
            if (filePart == null) {
                return ResponseEntity.badRequest().body("No se recibió archivo");
            }

            String nombreFinal = "firmado_" + emision.getNumeroCertificado().replace("-", "_") + "_" + System.currentTimeMillis() + ".pdf";
            File carpeta = new File(pdfFirmadosDir);
            if (!carpeta.exists()) carpeta.mkdirs();
            File destino = new File(carpeta, nombreFinal);
            try (InputStream is = filePart.getInputStream()) {
                Files.copy(is, destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            // 1) Persistir SIEMPRE que el PDF firmado ya quedó guardado en disco,
// ANTES de intentar el envío de correo. Así, si el correo falla o truena,
// el certificado ya queda registrado como FIRMADO en BD.
            emision.setRutaPdfFirmado(nombreFinal);
            emision.setEstadoFirma("FIRMADO");
            certificadosEmitidosRepository.save(emision);

// El token de correlación ya cumplió su función en cuanto el PDF quedó
// guardado; no debe depender del resultado del correo.
            docTokenMap.remove(emisionId);

// 2) Intentar el envío de correo de forma aislada: si falla (devuelve false
// o lanza excepción), no debe tumbar la respuesta ni afectar lo ya guardado.
            Usuario practicante = emision.getPracticante();
            boolean correoEnviado;
            try {
                byte[] pdfFirmadoBytes = Files.readAllBytes(destino.toPath());
                String nombreAdjunto = "Certificado_" + emision.getNumeroCertificado().replace("-", "_") + "_FIRMADO.pdf";
                String cuerpo = "Estimado/a " + practicante.getNombre() + ",\n\n"
                        + "Adjuntamos su certificado de prácticas firmado digitalmente.\n\n"
                        + "Número de certificado: " + emision.getNumeroCertificado() + "\n"
                        + "Fecha de emisión: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "\n\n"
                        + "Atentamente,\nUnidad de Recursos Humanos";

                correoEnviado = emailService.enviarCorreoConAdjunto(
                        practicante.getCorreo(),
                        "Certificado de Prácticas - Municipalidad Distrital de La Victoria",
                        cuerpo,
                        pdfFirmadoBytes,
                        nombreAdjunto,
                        "munilavictoriachiclayo@zohomail.com",
                        "Unidad de Recursos Humanos"
                );
            } catch (Exception mailEx) {
                System.err.println("Error al enviar correo del certificado firmado (emisionId=" + emisionId + "): " + mailEx.getMessage());
                mailEx.printStackTrace();
                correoEnviado = false;
            }

            emision.setCorreoEnviado(correoEnviado);
            certificadosEmitidosRepository.save(emision);

            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            System.err.println("Error en uploadPdfFirmado: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Error al procesar el archivo: " + e.getMessage());
        }
    }

    @GetMapping("/descargar/{emisionId}")
    public ResponseEntity<byte[]> descargarPdfFirmado(@PathVariable Long emisionId) {
        CertificadosEmitidos emision = certificadosEmitidosRepository.findById(emisionId).orElse(null);
        if (emision == null || emision.getRutaPdfFirmado() == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            File archivo = new File(pdfFirmadosDir, emision.getRutaPdfFirmado());
            byte[] bytes = Files.readAllBytes(archivo.toPath());
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=certificado_firmado_" + emision.getNumeroCertificado() + ".pdf")
                    .body(bytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}