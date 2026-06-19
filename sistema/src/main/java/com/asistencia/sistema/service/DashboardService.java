package com.asistencia.sistema.service;

import com.asistencia.sistema.dto.DashboardDiario;
import com.asistencia.sistema.model.RegistroAsistencia;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.RegistroAsistenciaRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private RegistroAsistenciaRepository registroRepo;

    @Autowired
    private UsuarioRepository usuarioRepo;

    @Autowired
    private ReporteService reporteService;

    public DashboardDiario obtenerDashboardGeneral(LocalDate fecha) {
        return reporteService.obtenerDashboard(fecha);
    }

    public DashboardDiario obtenerDashboardPorArea(LocalDate fecha, String areaNombre) {
        List<RegistroAsistencia> registros = registroRepo.findByFecha(
                fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay());

        // Filtrar solo los registros de usuarios del área indicada
        List<RegistroAsistencia> deArea = registros.stream()
                .filter(r -> r.getUsuario().getArea() != null
                        && areaNombre.equals(r.getUsuario().getArea().getNombre()))
                .collect(Collectors.toList());

        // Contar usuarios únicos que tengan una ENTRADA válida (A_TIEMPO o TARDANZA)
        Set<String> dnisAsistencia = deArea.stream()
                .filter(r -> r.getTipo().equals("ENTRADA") &&
                        ("A_TIEMPO".equals(r.getEstado()) || "TARDANZA".equals(r.getEstado())))
                .map(r -> r.getUsuario().getDni())
                .collect(Collectors.toSet());
        long asistencias = dnisAsistencia.size();

        long tardanzas = deArea.stream().filter(r -> "TARDANZA".equals(r.getEstado())).count();
        long faltas = deArea.stream().filter(r -> "FALTA".equals(r.getEstado())).count();
        long justificados = deArea.stream().filter(r -> "JUSTIFICADO".equals(r.getEstado())).count();

        return new DashboardDiario(fecha.toString(), asistencias, tardanzas, faltas, justificados);
    }

    public Map<String, Object> resumenPracticante(String dni) {
        Usuario user = usuarioRepo.findByDni(dni).orElse(null);
        if (user == null) return Collections.singletonMap("error", "Usuario no encontrado");

        long diasAsistidos = registroRepo.countDiasAsistidos(dni);
        Double totalHoras = registroRepo.sumHorasTrabajadas(dni);  // ¡Usar suma, no promedio!
        if (totalHoras == null) totalHoras = 0.0;

        Map<String, Object> resp = new HashMap<>();
        resp.put("dni", user.getDni());
        resp.put("nombre", user.getNombre() + " " + user.getApellido());
        resp.put("area", user.getArea() != null ? user.getArea().getNombre() : "Sin área");
        resp.put("diasAsistidos", diasAsistidos);
        resp.put("totalHoras", Math.round(totalHoras * 10.0) / 10.0);
        return resp;
    }
}