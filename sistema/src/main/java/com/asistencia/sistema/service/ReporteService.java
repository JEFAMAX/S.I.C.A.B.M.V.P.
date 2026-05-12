package com.asistencia.sistema.service;

import com.asistencia.sistema.dto.DashboardDiario;
import com.asistencia.sistema.model.RegistroAsistencia;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.RegistroAsistenciaRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    @Autowired
    private RegistroAsistenciaRepository registroRepo;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private AsistenciaService asistenciaService;

    // Obtener todos los registros de un día
    public List<RegistroAsistencia> obtenerRegistrosDelDia(LocalDate fecha) {
        return registroRepo.findByFecha(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay());
    }

    // Dashboard con totales del día
    public DashboardDiario obtenerDashboard(LocalDate fecha) {
        List<RegistroAsistencia> registros = obtenerRegistrosDelDia(fecha);

        Set<String> dnisAsistencia = registros.stream()
                .filter(r -> r.getTipo().equals("ENTRADA") &&
                        ("A_TIEMPO".equals(r.getEstado()) || "TARDANZA".equals(r.getEstado())))
                .map(r -> r.getUsuario().getDni())
                .collect(Collectors.toSet());
        long asistencias = dnisAsistencia.size();

        long tardanzas   = registros.stream().filter(r -> "TARDANZA".equals(r.getEstado())).count();
        long faltas      = registros.stream().filter(r -> "FALTA".equals(r.getEstado())).count();
        long justificados = registros.stream().filter(r -> "JUSTIFICADO".equals(r.getEstado())).count();

        return new DashboardDiario(fecha.toString(), asistencias, tardanzas, faltas, justificados);
    }

    // Generar Excel diario general
    public byte[] generarExcelDiario(LocalDate fecha) throws Exception {
        List<RegistroAsistencia> registros = obtenerRegistrosDelDia(fecha);
        return generarExcelDesdeRegistros(registros, fecha);
    }

    // Generar Excel personal (solo registros del usuario autenticado)
    public byte[] generarExcelPorUsuario(LocalDate fecha, String dni) throws Exception {
        Usuario usuario = usuarioRepository.findByDni(dni)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        List<RegistroAsistencia> registros = asistenciaService.obtenerRegistrosDelDia(usuario, fecha);
        return generarExcelDesdeRegistros(registros, fecha);
    }

    // Método auxiliar para Excel (ya existente)
    private byte[] generarExcelDesdeRegistros(List<RegistroAsistencia> registros, LocalDate fecha) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Asistencia " + fecha);

        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("DNI");
        header.createCell(1).setCellValue("Nombre");
        header.createCell(2).setCellValue("Apellido");
        header.createCell(3).setCellValue("Tipo");
        header.createCell(4).setCellValue("Fecha/Hora");
        header.createCell(5).setCellValue("Estado");
        header.createCell(6).setCellValue("Horas Trabajadas");
        header.createCell(7).setCellValue("Minutos Trabajados");

        int rowNum = 1;
        for (RegistroAsistencia r : registros) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(r.getUsuario().getDni());
            row.createCell(1).setCellValue(r.getUsuario().getNombre());
            row.createCell(2).setCellValue(r.getUsuario().getApellido());
            row.createCell(3).setCellValue(r.getTipo());
            row.createCell(4).setCellValue(r.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            row.createCell(5).setCellValue(r.getEstado());
            row.createCell(6).setCellValue(r.getHorasTrabajadas());
            row.createCell(7).setCellValue(Math.round(r.getHorasTrabajadas() * 60));
        }

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        workbook.write(bos);
        workbook.close();
        return bos.toByteArray();
    }

    // ========== NUEVO: Generar PDF diario ==========
    public byte[] generarPdfDiario(LocalDate fecha) throws Exception {
        List<RegistroAsistencia> registros = obtenerRegistrosDelDia(fecha);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(bos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);

        // Título
        document.add(new Paragraph("Reporte de Asistencia - " + fecha.toString())
                .setBold().setFontSize(16));
        document.add(new Paragraph(" ")); // espacio

        // Tabla con los datos
        Table table = new Table(5);
        table.addCell("DNI");
        table.addCell("Nombre");
        table.addCell("Tipo");
        table.addCell("Estado");
        table.addCell("Horas");

        for (RegistroAsistencia r : registros) {
            table.addCell(r.getUsuario().getDni());
            table.addCell(r.getUsuario().getNombre() + " " + r.getUsuario().getApellido());
            table.addCell(r.getTipo());
            table.addCell(r.getEstado());
            table.addCell(String.valueOf(r.getHorasTrabajadas()));
        }
        document.add(table);
        document.close();

        return bos.toByteArray();
    }
}