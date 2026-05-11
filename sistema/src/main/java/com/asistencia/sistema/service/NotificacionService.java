package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Solicitud;
import com.asistencia.sistema.model.SolicitudRecuperacion;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.SolicitudRepository;
import com.asistencia.sistema.repository.SolicitudRecuperacionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class NotificacionService {

    @Autowired
    private SolicitudRepository solicitudRepository;

    @Autowired
    private SolicitudRecuperacionRepository recuperacionRepository;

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

        // Verificar el estado de la última solicitud de recuperación de contraseña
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