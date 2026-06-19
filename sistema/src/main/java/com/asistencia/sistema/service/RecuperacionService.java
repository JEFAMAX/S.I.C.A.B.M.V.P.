package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.SolicitudRecuperacion;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.SolicitudRecuperacionRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Service
public class RecuperacionService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SolicitudRecuperacionRepository solicitudRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    public void solicitarRecuperacion(String dni, String contacto) {
        Optional<Usuario> userOpt = usuarioRepository.findByDni(dni);
        if (userOpt.isEmpty()) throw new RuntimeException("El DNI no está registrado.");

        Usuario usuario = userOpt.get();

        // ─── NUEVO: SI ES ADMINISTRADOR, SE AUTO‑APRUEBA Y SE ENVÍA EL CÓDIGO POR CORREO ───
        if (usuario.getRol() == Rol.ADMIN) {
            // Generar contraseña temporal de 6 dígitos
            String temporal = String.format("%06d", new Random().nextInt(1000000));
            String hashTemporal = passwordEncoder.encode(temporal);

            usuario.setPasswordTemporal(hashTemporal);
            usuario.setExpiracionTemporal(LocalDateTime.now().plusMinutes(20));
            usuario.setCambioPasswordRequerido(true);
            usuario.setBloqueado(false);
            usuario.setIntentosFallidos(0);
            usuarioRepository.save(usuario);

            // Enviar el código temporal al correo del administrador
            if (usuario.getCorreo() != null && !usuario.getCorreo().isEmpty()) {
                emailService.enviarCorreo(
                        usuario.getCorreo(),
                        "Recuperación de Contraseña – Municipalidad de La Victoria",
                        "Código de verificación (válido por 20 minutos): " + temporal
                );
            } else {
                throw new RuntimeException("El administrador no tiene un correo electrónico registrado. Contacte al soporte técnico.");
            }
            return; // No se crea solicitud pendiente, el código ya fue enviado
        }

        // Para el resto de roles, el flujo sigue igual: se crea una solicitud pendiente
        Optional<SolicitudRecuperacion> ultima = solicitudRepository
                .findTopByDniAndFechaCreacionAfterOrderByFechaCreacionDesc(dni, LocalDateTime.now().minusMinutes(5));
        if (ultima.isPresent()) throw new RuntimeException("Ya ha enviado una solicitud recientemente. Espere 5 minutos.");

        SolicitudRecuperacion solicitud = new SolicitudRecuperacion();
        solicitud.setDni(dni);
        solicitud.setContacto(contacto);
        solicitudRepository.save(solicitud);
    }

    public List<SolicitudRecuperacion> listarPendientes() {
        return solicitudRepository.findByEstado("PENDIENTE");
    }

    public String aprobarSolicitud(Long solicitudId) {
        SolicitudRecuperacion solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada."));
        if (!"PENDIENTE".equals(solicitud.getEstado())) throw new RuntimeException("La solicitud ya fue procesada.");

        Optional<Usuario> userOpt = usuarioRepository.findByDni(solicitud.getDni());
        if (userOpt.isEmpty()) throw new RuntimeException("Usuario asociado no encontrado.");
        Usuario usuario = userOpt.get();

        String temporal = String.format("%06d", new Random().nextInt(1000000));
        String hashTemporal = passwordEncoder.encode(temporal);

        usuario.setPasswordTemporal(hashTemporal);
        usuario.setExpiracionTemporal(LocalDateTime.now().plusMinutes(20));
        usuario.setCambioPasswordRequerido(true);
        usuario.setBloqueado(false);
        usuario.setIntentosFallidos(0);
        usuarioRepository.save(usuario);

        solicitud.setEstado("APROBADA");
        solicitud.setPasswordTemporalPlano(temporal); // Guardar plano para mostrarlo
        solicitudRepository.save(solicitud);

        // Enviar correo de notificación al usuario
        if (usuario.getCorreo() != null && !usuario.getCorreo().isEmpty()) {
            emailService.enviarCorreo(
                    usuario.getCorreo(),
                    "Recuperación de Contraseña – Municipalidad de La Victoria",
                    "Su solicitud ha sido APROBADA.\n\nContraseña temporal: " + temporal +
                            "\n\nEsta contraseña expira en 20 minutos. Debe cambiarla al iniciar sesión."
            );
        }
        return temporal;
    }

    public void rechazarSolicitud(Long solicitudId) {
        SolicitudRecuperacion solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada."));
        solicitud.setEstado("RECHAZADA");
        solicitudRepository.save(solicitud);

        // Enviar correo de notificación al usuario
        Optional<Usuario> userOpt = usuarioRepository.findByDni(solicitud.getDni());
        if (userOpt.isPresent()) {
            Usuario usuario = userOpt.get();
            if (usuario.getCorreo() != null && !usuario.getCorreo().isEmpty()) {
                emailService.enviarCorreo(
                        usuario.getCorreo(),
                        "Recuperación de Contraseña – Municipalidad de La Victoria",
                        "Su solicitud ha sido RECHAZADA.\n\nPor favor, contacte al administrador para más información."
                );
            }
        }
    }

    public boolean validarPasswordTemporal(Usuario usuario, String passwordIngresada) {
        if (usuario.getPasswordTemporal() != null && usuario.getExpiracionTemporal() != null) {
            if (LocalDateTime.now().isBefore(usuario.getExpiracionTemporal())) {
                return passwordEncoder.matches(passwordIngresada, usuario.getPasswordTemporal());
            }
        }
        return false;
    }

    public Optional<SolicitudRecuperacion> obtenerUltimaSolicitud(String dni) {
        return solicitudRepository.findTopByDniOrderByFechaCreacionDesc(dni);
    }
}