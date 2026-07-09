package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Usuario;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.io.image.ImageDataFactory;
import java.io.InputStream;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
public class CertificadoService {

    public byte[] generarCertificadoPDF(Usuario practicante, Usuario firmante,
                                        String numeroCertificado, String numeroInforme,
                                        String numeroInformeSecundario,
                                        LocalDateTime fechaInicio, LocalDateTime fechaFin,
                                        double horasAcumuladas) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(bos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf);

            doc.setMargins(40, 55, 45, 55);

            PdfFont helvetica = PdfFontFactory.createFont("Helvetica");
            PdfFont helveticaBold = PdfFontFactory.createFont("Helvetica-Bold");
            doc.setFont(helvetica);

            // ========== ENCABEZADO ==========
            try {
                byte[] logoBytes;
                try (InputStream is = getClass().getClassLoader().getResourceAsStream("static/img/logo.png")) {
                    if (is == null) throw new java.io.FileNotFoundException("logo.png no encontrado en el classpath");
                    logoBytes = is.readAllBytes();
                }
                Image logo = new Image(ImageDataFactory.create(logoBytes));
                logo.scaleToFit(60, 60);
                logo.setFixedPosition(55, pdf.getDefaultPageSize().getTop() - 90);
                doc.add(logo);
            } catch (Exception ignored) {}

            Paragraph headerText = new Paragraph()
                    .add(new Text("Municipalidad Distrital de\n").setFontSize(10).setFont(helvetica))
                    .add(new Text("LA VICTORIA").setFontSize(18).setFont(helveticaBold));
            headerText.setFixedPosition(125, pdf.getDefaultPageSize().getTop() - 75, 300);
            doc.add(headerText);

            Paragraph numCert = new Paragraph("N.º " + numeroCertificado)
                    .setFontSize(12).setFont(helvetica);
            numCert.setFixedPosition(55, pdf.getDefaultPageSize().getTop() - 40,
                    pdf.getDefaultPageSize().getWidth() - 110);
            numCert.setTextAlignment(TextAlignment.RIGHT);
            doc.add(numCert);

            doc.add(new Paragraph("\n\n\n"));

            // ========== DETERMINAR GÉNEROS ==========
            String sexoPracticante = practicante.getSexo() != null ? practicante.getSexo() : "Masculino";
            String sexoFirmante = firmante.getSexo() != null ? firmante.getSexo() : "Femenino";

            boolean practicanteMasculino = "Masculino".equalsIgnoreCase(sexoPracticante) || "M".equalsIgnoreCase(sexoPracticante);
            boolean firmanteMasculino = "Masculino".equalsIgnoreCase(sexoFirmante) || "M".equalsIgnoreCase(sexoFirmante);

            // Términos para el practicante
            String joven = practicanteMasculino ? "Al joven " : "A la joven ";
            String identificado = practicanteMasculino ? "identificado" : "identificada";
            String interesado = practicanteMasculino ? "interesado" : "interesada";
            String articuloPracticante = practicanteMasculino ? "el" : "la";

            // Obtener el nombre del área del firmante desde la base de datos
            String nombreAreaFirmante = firmante.getArea() != null ? firmante.getArea().getNombre() : "RECURSOS HUMANOS";

            // Términos para el firmante (dinámicos según el área real)
            String tituloFirmante = firmanteMasculino
                    ? "EL QUE SUSCRIBE, JEFE DE " + nombreAreaFirmante.toUpperCase()
                    : "LA QUE SUSCRIBE, JEFA DE " + nombreAreaFirmante.toUpperCase();
            String cargoFirmanteTexto = firmanteMasculino
                    ? "JEFE DE " + nombreAreaFirmante.toUpperCase()
                    : "JEFA DE " + nombreAreaFirmante.toUpperCase();

            // ========== TEXTO INTRODUCTORIO ==========
            Paragraph intro = new Paragraph()
                    .add(new Text(tituloFirmante + "\n")
                            .setFontSize(11).setFont(helveticaBold))
                    .add(new Text("DE LA MUNICIPALIDAD DE LA VICTORIA, EXTIENDE EL PRESENTE:")
                            .setFontSize(11).setFont(helveticaBold));
            intro.setTextAlignment(TextAlignment.CENTER);
            doc.add(intro);
            doc.add(new Paragraph("\n"));

            // ========== TÍTULO PRINCIPAL ==========
            Paragraph titulo = new Paragraph("CERTIFICADO DE PRÁCTICAS")
                    .setFontSize(22)
                    .setFont(helveticaBold)
                    .setTextAlignment(TextAlignment.CENTER);
            doc.add(titulo);

            // Línea de subrayado
            Paragraph subrayado = new Paragraph(" ")
                    .setBorderBottom(new com.itextpdf.layout.borders.SolidBorder(1.5f))
                    .setWidth(360)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginLeft(120)
                    .setMarginRight(120);
            doc.add(subrayado);
            doc.add(new Paragraph("\n"));

            // ========== CUERPO DEL CERTIFICADO ==========
            String nombreCompleto = practicante.getNombre() + " " + practicante.getApellido();
            String dni = practicante.getDni();
            String carrera = practicante.getCarrera() != null ? practicante.getCarrera() : "(carrera no registrada)";
            String universidad = practicante.getUniversidad() != null ? practicante.getUniversidad() : "(universidad no registrada)";
            String area = practicante.getArea() != null ? practicante.getArea().getNombre() : "la entidad";

            DateTimeFormatter df = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy");
            String fechaInicioStr = fechaInicio != null ? fechaInicio.format(df) : "fecha no disponible";
            String fechaFinStr = fechaFin != null ? fechaFin.format(df) : "fecha no disponible";

            // Mostrar horas acumuladas reales
            long horas = Math.round(horasAcumuladas);
            String duracion = horas + " hora" + (horas != 1 ? "s" : "");

            Paragraph cuerpo = new Paragraph()
                    .setFontSize(12)
                    .setFixedLeading(18)
                    .setTextAlignment(TextAlignment.JUSTIFIED)
                    .add(joven)
                    .add(new Text(nombreCompleto).setFont(helveticaBold))
                    .add(", " + identificado + " con DNI N.º ")
                    .add(new Text(dni).setFont(helveticaBold))
                    .add(", estudiante de la carrera profesional de ")
                    .add(new Text(carrera).setFont(helveticaBold))
                    .add(" de la ")
                    .add(new Text(universidad).setFont(helveticaBold))
                    .add(", quien realizó sus Prácticas Pre Profesionales en ")
                    .add(new Text(area).setFont(helveticaBold))
                    .add(", de la Municipalidad Distrital de La Victoria, desde el ")
                    .add(new Text(fechaInicioStr).setFont(helveticaBold))
                    .add(" al ")
                    .add(new Text(fechaFinStr).setFont(helveticaBold))
                    .add(" (" + duracion + ").");
            doc.add(cuerpo);
            doc.add(new Paragraph("\n"));

            Paragraph segundo = new Paragraph()
                    .setFontSize(12)
                    .setFixedLeading(18)
                    .setTextAlignment(TextAlignment.JUSTIFIED)
                    .add("Se extiende el presente, de acuerdo a lo indicado en el Informe N.º ")
                    .add(new Text(numeroInforme).setFont(helveticaBold))
                    .add(" otorgado por la responsable de prácticas y a solicitud d" + articuloPracticante + " " + interesado + ", para los fines que estime conveniente.");
            doc.add(segundo);
            doc.add(new Paragraph("\n\n"));

            LocalDate fechaEmision = LocalDate.now();
            Paragraph fecha = new Paragraph("La Victoria, " + fechaEmision.format(df))
                    .setFontSize(12)
                    .setTextAlignment(TextAlignment.RIGHT);
            doc.add(fecha);
            doc.add(new Paragraph("\n\n\n\n"));

            Paragraph espacioFirma = new Paragraph(" ")
                    .setHeight(50)
                    .setTextAlignment(TextAlignment.CENTER);
            doc.add(espacioFirma);

            // NUEVO: texto "Firmado digitalmente por:"
            Paragraph firmadoDigitalmente = new Paragraph("Firmado digitalmente por:")
                    .setFontSize(10)
                    .setTextAlignment(TextAlignment.CENTER);
            doc.add(firmadoDigitalmente);

            Paragraph nombreFirmante = new Paragraph(firmante.getNombre() + " " + firmante.getApellido())
                    .setFontSize(12)
                    .setFont(helveticaBold)
                    .setTextAlignment(TextAlignment.CENTER);
            doc.add(nombreFirmante);

            Paragraph cargoFirmante = new Paragraph(cargoFirmanteTexto)
                    .setFontSize(10)
                    .setTextAlignment(TextAlignment.CENTER);
            doc.add(cargoFirmante);

            doc.add(new Paragraph("\n"));

            Paragraph pieIzq = new Paragraph()
                    .setFontSize(8)
                    .setFixedLeading(12)
                    .add("c.c. archivo\n")
                    .add("Inf. N.º " + numeroInforme + "\n")
                    .add("Informe N.º " + numeroInformeSecundario);
            pieIzq.setFixedPosition(55, 80, 200);
            doc.add(pieIzq);

            // Línea separadora inferior
            Paragraph lineFooter = new Paragraph(" ")
                    .setBorderBottom(new com.itextpdf.layout.borders.SolidBorder(0.5f))
                    .setWidth(430)
                    .setMarginLeft(25)
                    .setMarginRight(25);
            lineFooter.setFixedPosition(55, 70, pdf.getDefaultPageSize().getWidth() - 110);
            doc.add(lineFooter);

            Paragraph piePagina = new Paragraph()
                    .setFontSize(9)
                    .setTextAlignment(TextAlignment.CENTER)
                    .add(new Text("CIUDAD DE PROGRESO\n").setFont(helveticaBold))
                    .add("Av. Unión N.º 1696, La Victoria - Chiclayo\n")
                    .add("www.gob.pe/munilavictoria-chiclayo");
            piePagina.setFixedPosition(55, 25, pdf.getDefaultPageSize().getWidth() - 110);
            doc.add(piePagina);

            doc.close();
            return bos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Error al generar el PDF del certificado", e);
        }
    }
}