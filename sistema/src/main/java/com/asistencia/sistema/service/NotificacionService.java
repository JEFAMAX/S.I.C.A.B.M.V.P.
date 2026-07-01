package com.asistencia.sistema.service;

import com.asistencia.sistema.model.*;
import com.asistencia.sistema.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class NotificacionService {

    @Autowired
    private SolicitudRepository solicitudRepository;

    @Autowired
    private SolicitudRecuperacionRepository recuperacionRepository;

    @Autowired
    private HorarioUsuarioRepository horarioUsuarioRepository;

    @Autowired
    private RegistroAsistenciaRepository registroRepo;

    @Autowired
    private UsuarioRepository usuarioRepository;

    public Map<String, Object> obtenerNotificaciones(Usuario usuario) {
        Map<String, Object> resultado = new LinkedHashMap<>();
        List<String> mensajes = new ArrayList<>();
        int conteoPendientes = 0;
        String rol = usuario.getRol().name();

        // ADMIN y RRHH: solicitudes de corrección y recuperación pendientes
        if ("ADMIN".equals(rol) || "RRHH".equals(rol)) {
            List<Solicitud> correccionesPendientes = solicitudRepository.findByEstado("PENDIENTE");
            List<SolicitudRecuperacion> recuperacionesPendientes = recuperacionRepository.findByEstado("PENDIENTE");
            int total = correccionesPendientes.size() + recuperacionesPendientes.size();
            if (total > 0) {
                mensajes.add("Tiene " + total + " solicitudes pendientes de revisión.");
                conteoPendientes = total;
            }
        }

        // JEFE: notificación si un practicante de su área llegó al 100%
        if ("JEFE".equals(rol)) {
            List<Usuario> jefes = usuarioRepository.findByDni(usuario.getDni());
            Usuario jefe = jefes.isEmpty() ? null : jefes.get(0);
            if (jefe != null && jefe.getArea() != null) {
                List<Usuario> practicantes = usuarioRepository.findByRol(Rol.PRACTICANTE)
                        .stream()
                        .filter(p -> p.getArea() != null && p.getArea().equals(jefe.getArea()))
                        .collect(Collectors.toList());
                for (Usuario p : practicantes) {
                    HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(p).orElse(null);
                    double totalHoras = (horario != null && horario.getHorasContrato() != null) ? horario.getHorasContrato() : 360;
                    Double acumuladas = registroRepo.sumHorasTrabajadas(p.getDni());
                    if (acumuladas != null && acumuladas >= totalHoras && !p.isCertificadoAprobado()) {
                        mensajes.add("El practicante " + p.getApellido() + " " + p.getNombre() + " ha culminado sus prácticas. Por favor validar.");
                        conteoPendientes++;
                    }
                }
            }
        }

        // PRACTICANTE y OPERADOR: última solicitud de corrección resuelta
        if ("PRACTICANTE".equals(rol) || "OPERADOR".equals(rol)) {
            List<Solicitud> historial = solicitudRepository.findByUsuarioOrderByFechaCreacionDesc(usuario);
            if (!historial.isEmpty()) {
                Solicitud ultima = historial.get(0);
                if ("APROBADO".equals(ultima.getEstado())) {
                    mensajes.add("Su solicitud de " + ultima.getTipo().toLowerCase() + " fue aprobada.");
                } else if ("RECHAZADO".equals(ultima.getEstado())) {
                    mensajes.add("Su solicitud de " + ultima.getTipo().toLowerCase() + " fue rechazada.");
                }
            }
        }

        // Última solicitud de recuperación de contraseña para cualquier rol
        Optional<SolicitudRecuperacion> ultimaRec = recuperacionRepository
                .findTopByDniOrderByFechaCreacionDesc(usuario.getDni());
        if (ultimaRec.isPresent()) {
            SolicitudRecuperacion rec = ultimaRec.get();
            if ("APROBADA".equals(rec.getEstado())) {
                mensajes.add("Su solicitud de recuperación de contraseña fue aprobada. Use la contraseña temporal proporcionada.");
            } else if ("RECHAZADA".equals(rec.getEstado())) {
                mensajes.add("Su solicitud de recuperación de contraseña fue rechazada. Contacte al administrador.");
            }
        }

        resultado.put("notificaciones", mensajes);
        resultado.put("pendientes", conteoPendientes);
        return resultado;
    }
}