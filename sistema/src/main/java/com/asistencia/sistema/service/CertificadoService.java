package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Usuario;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
public class CertificadoService {

    public byte[] generarCertificadoPDF(Usuario practicante, Usuario firmante,
                                        String numeroCertificado, String numeroInforme,
                                        String numeroInformeSecundario,
                                        LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(bos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);

            // === FORMATO EXACTO DEL CERTIFICADO (según el usuario) ===

            // Línea 1
            document.add(new Paragraph("Municipalidad Distrital de La Victoria")
                    .setBold().setFontSize(14).setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(" "));

            // N.º certificado
            document.add(new Paragraph("N.º " + numeroCertificado)
                    .setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(" "));

            // Texto LA QUE SUSCRIBE...
            document.add(new Paragraph("LA QUE SUSCRIBE, JEFE DE LA UNIDAD DE RECURSOS HUMANOS DE LA MUNICIPALIDAD DE LA VICTORIA, EXTIENDE EL PRESENTE:")
                    .setFontSize(12).setTextAlignment(TextAlignment.JUSTIFIED));
            document.add(new Paragraph(" "));

            // CERTIFICADO DE PRACTICAS (centrado y mayúsculas)
            document.add(new Paragraph("CERTIFICADO DE PRACTICAS")
                    .setBold().setFontSize(16).setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(" "));

            // Párrafo principal
            String nombreCompleto = practicante.getNombre() + " " + practicante.getApellido();
            String dniPract = practicante.getDni();
            String carrera = practicante.getCarrera() != null ? practicante.getCarrera() : "(carrera no registrada)";
            String universidad = practicante.getUniversidad() != null ? practicante.getUniversidad() : "(universidad no registrada)";
            String area = practicante.getArea() != null ? practicante.getArea().getNombre() : "área no asignada";

            DateTimeFormatter df = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy");
            String fechaInicioStr = fechaInicio != null ? fechaInicio.format(df) : "fecha no disponible";
            String fechaFinStr = fechaFin != null ? fechaFin.format(df) : "fecha no disponible";

            // Duración en años, meses, días
            String duracion = calcularDuracion(fechaInicio, fechaFin);

            String parrafoPrincipal = "Se otorga el presente certificado a " + nombreCompleto
                    + ", identificado(a) con DNI N.º " + dniPract
                    + ", estudiante de la Escuela Profesional de " + carrera
                    + " de la Universidad " + universidad
                    + ", quien realizó sus prácticas Pre Profesionales en el " + area
                    + " de la Municipalidad Distrital de La Victoria, desde el " + fechaInicioStr
                    + " al " + fechaFinStr + ", (" + duracion + ").";
            document.add(new Paragraph(parrafoPrincipal)
                    .setFontSize(12).setTextAlignment(TextAlignment.JUSTIFIED));
            document.add(new Paragraph(" "));

            // Texto del informe
            String textoInforme = "Se extiende el presente, de acuerdo a lo indicado en el Informe N.º "
                    + numeroInforme + " otorgado por la responsable de practicas y a solicitud de la interesada, "
                    + "para los fines que estime conveniente.";
            document.add(new Paragraph(textoInforme)
                    .setFontSize(12).setTextAlignment(TextAlignment.JUSTIFIED));
            document.add(new Paragraph(" "));

            // Lugar y fecha
            LocalDate fechaEmision = LocalDate.now();
            document.add(new Paragraph("La Victoria, " + fechaEmision.format(df))
                    .setTextAlignment(TextAlignment.LEFT));
            document.add(new Paragraph(" "));
            document.add(new Paragraph(" "));

            // Firma
            document.add(new Paragraph("_____________________________________")
                    .setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(firmante.getNombre() + " " + firmante.getApellido())
                    .setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph("JEFE DE RECURSOS HUMANOS")
                    .setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(" "));

            // Placeholder para firma digital
            document.add(new Paragraph("[FIRMA DIGITAL PENDIENTE]")
                    .setFontSize(10).setTextAlignment(TextAlignment.CENTER));
            document.add(new Paragraph(" "));

            // Pie con informes
            document.add(new Paragraph("c.c. archivo"));
            document.add(new Paragraph("Inf. N.º " + numeroInforme));
            document.add(new Paragraph("Informe N.º " + numeroInformeSecundario));
            document.add(new Paragraph(" "));

            // Línea de ciudad de progreso y dirección
            String direccion = "Calle San Francisco N° 250, La Victoria, Chiclayo, Lambayeque";
            String sitioWeb = "www.munilavictoria.gob.pe";
            document.add(new Paragraph("CIUDAD DE PROGRESO"));
            document.add(new Paragraph(direccion + " | " + sitioWeb));

            document.close();
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error al generar el PDF del certificado", e);
        }
    }

    private String calcularDuracion(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null) return "periodo no disponible";
        LocalDate dIni = inicio.toLocalDate();
        LocalDate dFin = fin.toLocalDate();
        Period periodo = Period.between(dIni, dFin);
        StringBuilder sb = new StringBuilder();
        if (periodo.getYears() > 0) {
            sb.append(periodo.getYears()).append(" año(s) ");
        }
        if (periodo.getMonths() > 0) {
            sb.append(periodo.getMonths()).append(" mes(es) ");
        }
        sb.append(periodo.getDays()).append(" día(s)");
        return sb.toString().trim();
    }
}
