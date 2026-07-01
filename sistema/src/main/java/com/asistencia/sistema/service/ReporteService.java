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
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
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

    // Dashboard con totales del día (corregido para contar usuarios únicos)
    public DashboardDiario obtenerDashboard(LocalDate fecha) {
        List<RegistroAsistencia> registros = obtenerRegistrosDelDia(fecha);

        // Asistencias: usuarios únicos con ENTRADA válida (A_TIEMPO, TARDANZA o REGISTRO LIBRO)
        Set<String> dnisAsistencia = registros.stream()
                .filter(r -> r.getTipo().equals("ENTRADA") &&
                        ("A_TIEMPO".equals(r.getEstado()) || "TARDANZA".equals(r.getEstado())
                                || "REGISTRO LIBRO".equals(r.getEstado())))
                .map(r -> r.getUsuario().getDni())
                .collect(Collectors.toSet());
        long asistencias = dnisAsistencia.size();

        long tardanzas   = registros.stream().filter(r -> "TARDANZA".equals(r.getEstado())).count();
        long faltas      = registros.stream().filter(r -> "FALTA".equals(r.getEstado())).count();

        // Justificados: usuarios únicos que tienen al menos un registro REGISTRO LIBRO
        Set<String> dnisJustificados = registros.stream()
                .filter(r -> "REGISTRO LIBRO".equals(r.getEstado()))
                .map(r -> r.getUsuario().getDni())
                .collect(Collectors.toSet());
        long justificados = dnisJustificados.size();

        return new DashboardDiario(fecha.toString(), asistencias, tardanzas, faltas, justificados);
    }

    // Generar Excel diario general
    public byte[] generarExcelDiario(LocalDate fecha) throws Exception {
        List<RegistroAsistencia> registros = obtenerRegistrosDelDia(fecha);
        return generarExcelDesdeRegistros(registros, fecha);
    }

    // Generar Excel personal (agrupado por fecha: entrada/salida en una misma fila)
    public byte[] generarExcelPorUsuario(LocalDate fecha, String dni) throws Exception {
        List<Usuario> usuarios = usuarioRepository.findByDni(dni);
        if (usuarios.isEmpty()) throw new RuntimeException("Usuario no encontrado");
        Usuario usuario = usuarios.get(0); // tomar el primer usuario con ese DNI
        List<RegistroAsistencia> registros = asistenciaService.obtenerHistorial(usuario);

        // Agrupar por fecha
        Map<LocalDate, List<RegistroAsistencia>> grupos = new LinkedHashMap<>();
        for (RegistroAsistencia r : registros) {
            LocalDate f = r.getFechaHora().toLocalDate();
            grupos.computeIfAbsent(f, k -> new ArrayList<>()).add(r);
        }

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Historial " + usuario.getDni());

        Row titleRow = sheet.createRow(0);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("Historial de Asistencia - " + usuario.getNombre() + " " + usuario.getApellido());
        CellStyle titleStyle = workbook.createCellStyle();
        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 14);
        titleStyle.setFont(titleFont);
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

        Row dniRow = sheet.createRow(1);
        Cell dniCell = dniRow.createCell(0);
        dniCell.setCellValue("DNI: " + usuario.getDni());
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 3));
        sheet.createRow(2);

        Row header = sheet.createRow(3);
        header.createCell(0).setCellValue("Fecha");
        header.createCell(1).setCellValue("Hora Entrada / Hora Salida");
        header.createCell(2).setCellValue("Estado");
        header.createCell(3).setCellValue("Horas Trab.");

        int rowNum = 4;
        for (Map.Entry<LocalDate, List<RegistroAsistencia>> entry : grupos.entrySet()) {
            List<RegistroAsistencia> regs = entry.getValue();
            RegistroAsistencia entrada = regs.stream().filter(r -> "ENTRADA".equals(r.getTipo())).findFirst().orElse(null);
            RegistroAsistencia salida = regs.stream().filter(r -> "SALIDA".equals(r.getTipo())).findFirst().orElse(null);

            String horaEntrada = entrada != null ? entrada.getFechaHora().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "-";
            String horaSalida = salida != null ? salida.getFechaHora().toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "-";
            String estado = entrada != null ? entrada.getEstado().replace("_", " ") : (salida != null ? salida.getEstado().replace("_", " ") : "-");
            double horas = salida != null ? salida.getHorasTrabajadas() : 0;

            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(entry.getKey().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            row.createCell(1).setCellValue(horaEntrada + " / " + horaSalida);
            row.createCell(2).setCellValue(estado);
            row.createCell(3).setCellValue(Math.floor(horas));
        }

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        workbook.write(bos);
        workbook.close();
        return bos.toByteArray();
    }

    // Método auxiliar para Excel general (sin datos personales en título)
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

        document.add(new Paragraph("Reporte de Asistencia - " + fecha.toString())
                .setBold().setFontSize(16));
        document.add(new Paragraph(" "));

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