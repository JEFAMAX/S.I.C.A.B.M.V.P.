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

    /**
     * CAMBIO DE FIRMA: ahora recibe también el rol, porque con DNI duplicado
     * (admin/jefe) ya no se puede asumir "el primero de la lista" (get(0)).
     * El llamador (UsuarioController) debe pasar el rol que el usuario
     * seleccionó/indicó al pedir la recuperación.
     */
    public void solicitarRecuperacion(String dni, String contacto, Rol rol) {
        List<Usuario> usuarios = usuarioRepository.findByDni(dni);
        if (usuarios.isEmpty()) throw new RuntimeException("El DNI no está registrado.");

        Usuario usuario = usuarios.stream()
                .filter(u -> u.getRol() == rol)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No existe una cuenta con ese DNI y ese rol."));

        // ─── SI ES ADMINISTRADOR, SE AUTO‑APRUEBA Y SE ENVÍA EL CÓDIGO POR CORREO ───
        if (usuario.getRol() == Rol.ADMIN) {
            String temporal = String.format("%06d", new Random().nextInt(1000000));
            String hashTemporal = passwordEncoder.encode(temporal);

            usuario.setPasswordTemporal(hashTemporal);
            usuario.setExpiracionTemporal(LocalDateTime.now().plusMinutes(20));
            usuario.setCambioPasswordRequerido(true);
            usuario.setBloqueado(false);
            usuario.setIntentosFallidos(0);
            usuarioRepository.save(usuario);

            if (usuario.getCorreo() != null && !usuario.getCorreo().isEmpty()) {
                emailService.enviarCorreo(
                        usuario.getCorreo(),
                        "Recuperación de Contraseña – Municipalidad de La Victoria",
                        "Código de verificación (válido por 20 minutos): " + temporal
                );
            } else {
                throw new RuntimeException("El administrador no tiene un correo electrónico registrado. Contacte al soporte técnico.");
            }
            return;
        }

        // Para el resto de roles, se crea una solicitud pendiente
        Optional<SolicitudRecuperacion> ultima = solicitudRepository
                .findTopByDniAndFechaCreacionAfterOrderByFechaCreacionDesc(dni, LocalDateTime.now().minusMinutes(5));
        if (ultima.isPresent()) throw new RuntimeException("Ya ha enviado una solicitud recientemente. Espere 5 minutos.");

        SolicitudRecuperacion solicitud = new SolicitudRecuperacion();
        solicitud.setDni(dni);
        solicitud.setContacto(contacto);
        solicitud.setRol(rol.name()); // NUEVO: queda registrado a qué cuenta aplica
        solicitudRepository.save(solicitud);
    }

    public List<SolicitudRecuperacion> listarPendientes() {
        return solicitudRepository.findByEstado("PENDIENTE");
    }

    public String aprobarSolicitud(Long solicitudId) {
        SolicitudRecuperacion solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada."));
        if (!"PENDIENTE".equals(solicitud.getEstado())) throw new RuntimeException("La solicitud ya fue procesada.");

        Usuario usuario = resolverUsuarioDeSolicitud(solicitud);

        String temporal = String.format("%06d", new Random().nextInt(1000000));
        String hashTemporal = passwordEncoder.encode(temporal);

        usuario.setPasswordTemporal(hashTemporal);
        usuario.setExpiracionTemporal(LocalDateTime.now().plusMinutes(20));
        usuario.setCambioPasswordRequerido(true);
        usuario.setBloqueado(false);
        usuario.setIntentosFallidos(0);
        usuarioRepository.save(usuario);

        solicitud.setEstado("APROBADA");
        solicitud.setPasswordTemporalPlano(temporal);
        solicitudRepository.save(solicitud);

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

        Usuario usuario = resolverUsuarioDeSolicitudOpcional(solicitud);
        if (usuario != null && usuario.getCorreo() != null && !usuario.getCorreo().isEmpty()) {
            emailService.enviarCorreo(
                    usuario.getCorreo(),
                    "Recuperación de Contraseña – Municipalidad de La Victoria",
                    "Su solicitud ha sido RECHAZADA.\n\nPor favor, contacte al administrador para más información."
            );
        }
    }

    /**
     * NUEVO: resuelve la cuenta correcta usando dni + rol guardado en la solicitud,
     * en vez de get(0). Si la solicitud es de datos antiguos sin rol (creada antes
     * de este fix), cae de vuelta a get(0) solo como último recurso.
     */
    private Usuario resolverUsuarioDeSolicitud(SolicitudRecuperacion solicitud) {
        List<Usuario> usuarios = usuarioRepository.findByDni(solicitud.getDni());
        if (usuarios.isEmpty()) throw new RuntimeException("Usuario asociado no encontrado.");

        if (solicitud.getRol() != null) {
            return usuarios.stream()
                    .filter(u -> u.getRol().name().equals(solicitud.getRol()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Usuario asociado no encontrado (rol no coincide)."));
        }
        return usuarios.get(0); // solicitudes viejas sin rol guardado
    }

    private Usuario resolverUsuarioDeSolicitudOpcional(SolicitudRecuperacion solicitud) {
        List<Usuario> usuarios = usuarioRepository.findByDni(solicitud.getDni());
        if (usuarios.isEmpty()) return null;

        if (solicitud.getRol() != null) {
            return usuarios.stream()
                    .filter(u -> u.getRol().name().equals(solicitud.getRol()))
                    .findFirst()
                    .orElse(usuarios.get(0));
        }
        return usuarios.get(0);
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