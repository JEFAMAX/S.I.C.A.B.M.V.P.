package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Solicitud;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.SolicitudRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class SolicitudService {

    @Autowired
    private SolicitudRepository solicitudRepository;

    // Crear una nueva solicitud (corrección o justificación)
    public Solicitud crearSolicitud(Usuario practicante, String tipo, String motivo, LocalDate fechaSolicitada) {
        Solicitud solicitud = new Solicitud();
        solicitud.setUsuario(practicante);
        solicitud.setTipo(tipo);
        solicitud.setMotivo(motivo);
        solicitud.setFechaSolicitada(fechaSolicitada);
        solicitud.setEstado("PENDIENTE");
        return solicitudRepository.save(solicitud);
    }

    // Listar todas las solicitudes de un usuario
    public List<Solicitud> obtenerSolicitudes(Usuario usuario) {
        return solicitudRepository.findByUsuarioOrderByFechaCreacionDesc(usuario);
    }

    // Listar solicitudes pendientes (para admin/rrhh)
    public List<Solicitud> listarPendientes() {
        return solicitudRepository.findByEstado("PENDIENTE");
    }

    // Aprobar una solicitud
    public Solicitud aprobarSolicitud(Long id) {
        Optional<Solicitud> opt = solicitudRepository.findById(id);
        if (opt.isPresent()) {
            Solicitud s = opt.get();
            s.setEstado("APROBADO");
            return solicitudRepository.save(s);
        }
        throw new RuntimeException("Solicitud no encontrada");
    }

    // Rechazar una solicitud
    public Solicitud rechazarSolicitud(Long id) {
        Optional<Solicitud> opt = solicitudRepository.findById(id);
        if (opt.isPresent()) {
            Solicitud s = opt.get();
            s.setEstado("RECHAZADO");
            return solicitudRepository.save(s);
        }
        throw new RuntimeException("Solicitud no encontrada");
    }

    // Guardar solicitud (usado en AsistenciaService para justificación automática)
    public Solicitud guardar(Solicitud solicitud) {
        return solicitudRepository.save(solicitud);
    }
}