package com.asistencia.sistema.service;

import com.asistencia.sistema.model.AuditoriaLog;
import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.AuditoriaLogRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditoriaService {

    @Autowired
    private AuditoriaLogRepository auditoriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    public void registrar(String usuarioDni, String accion, String detalle) {
        AuditoriaLog log = new AuditoriaLog(usuarioDni, accion, detalle, null);
        auditoriaRepository.save(log);
    }

    public List<AuditoriaLog> obtenerLogsDelDia(LocalDate fecha) {
        LocalDateTime inicio = fecha.atStartOfDay();
        LocalDateTime fin = fecha.plusDays(1).atStartOfDay();
        return auditoriaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(inicio, fin);
    }

    public List<AuditoriaLog> obtenerLogsPorUsuario(String dni) {
        return auditoriaRepository.findByUsuarioDniOrderByFechaHoraDesc(dni);
    }

    // Nuevo método para RRHH: excluye las acciones realizadas por administradores
    public List<AuditoriaLog> obtenerLogsDelDiaExcluyendoAdmin(LocalDate fecha) {
        LocalDateTime inicio = fecha.atStartOfDay();
        LocalDateTime fin = fecha.plusDays(1).atStartOfDay();
        List<AuditoriaLog> logs = auditoriaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(inicio, fin);
        // Obtener DNIs de todos los administradores
        List<String> adminDnis = usuarioRepository.findByRol(Rol.ADMIN).stream()
                .map(Usuario::getDni)
                .collect(Collectors.toList());
        // Filtrar los logs cuyo usuarioDni no sea de un admin
        return logs.stream()
                .filter(log -> !adminDnis.contains(log.getUsuarioDni()))
                .collect(Collectors.toList());
    }
}