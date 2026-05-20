package com.asistencia.sistema.controller;

import com.asistencia.sistema.dto.CambioPasswordRequest;
import com.asistencia.sistema.dto.DashboardDiario;
import com.asistencia.sistema.dto.DatosIA;
import com.asistencia.sistema.dto.HorarioRequest;
import com.asistencia.sistema.dto.LoginRequest;
import com.asistencia.sistema.dto.LoginResponse;
import com.asistencia.sistema.dto.RegistroRequest;
import com.asistencia.sistema.dto.SolicitudRequest;
import com.asistencia.sistema.dto.UsuarioInfo;
import com.asistencia.sistema.model.Area;
import com.asistencia.sistema.model.HorarioUsuario;
import com.asistencia.sistema.model.Pregunta;
import com.asistencia.sistema.model.RegistroAsistencia;
import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Solicitud;
import com.asistencia.sistema.model.SolicitudRecuperacion;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.AreaRepository;
import com.asistencia.sistema.repository.HorarioUsuarioRepository;
import com.asistencia.sistema.repository.RegistroAsistenciaRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import com.asistencia.sistema.service.AsistenciaService;
import com.asistencia.sistema.service.AuditoriaService;
import com.asistencia.sistema.service.CumpleañosService;
import com.asistencia.sistema.service.DashboardService;
import com.asistencia.sistema.service.DatosIAService;
import com.asistencia.sistema.service.EncuestaService;
import com.asistencia.sistema.service.LoginResult;
import com.asistencia.sistema.service.NotificacionService;
import com.asistencia.sistema.service.RecuperacionService;
import com.asistencia.sistema.service.ReporteService;
import com.asistencia.sistema.service.SolicitudService;
import com.asistencia.sistema.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import com.asistencia.sistema.model.AuditoriaLog;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class UsuarioController {

    @Autowired private UsuarioService usuarioService;
    @Autowired private AuditoriaService auditoriaService;
    @Autowired private CumpleañosService cumpleañosService;
    @Autowired private EncuestaService encuestaService;
    @Autowired private NotificacionService notificacionService;
    @Autowired private DatosIAService datosIAService;
    @Autowired private RegistroAsistenciaRepository registroRepo;
    @Autowired private DashboardService dashboardService;
    @Autowired private AreaRepository areaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RecuperacionService recuperacionService;
    @Autowired private AsistenciaService asistenciaService;
    @Autowired private HorarioUsuarioRepository horarioUsuarioRepository;
    @Autowired private SolicitudService solicitudService;
    @Autowired private ReporteService reporteService;
    @Autowired private BCryptPasswordEncoder passwordEncoder;

    // ========== CREAR USUARIO (solo admin) ==========
    @PostMapping("/crear")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> crearUsuario(@RequestBody Usuario usuario) {
        try {
            Usuario nuevo = usuarioService.guardar(usuario);
            return ResponseEntity.ok(nuevo);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // ========== CREAR PRACTICANTE ==========
    @PostMapping("/crear-practicante")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<Usuario> crearPracticante(@RequestBody Usuario usuario) {
        usuario.setRol(Rol.PRACTICANTE);
        Usuario nuevo = usuarioService.guardar(usuario);
        return ResponseEntity.ok(nuevo);
    }

    // ========== REGISTRO PÚBLICO ==========
    @PostMapping("/registro")
    public ResponseEntity<String> registrarPracticante(@RequestBody RegistroRequest request) {
        try {
            usuarioService.registrarPracticante(request);
            return ResponseEntity.ok("Registro exitoso. Sus datos serán verificados posteriormente.");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // ========== LOGIN ==========
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest loginReq,
            HttpServletRequest request,
            HttpServletResponse response) {

        LoginResult result = usuarioService.login(loginReq.getDni(), loginReq.getPassword());

        if (result.isSuccess()) {
            Usuario user = result.getUsuario();

            if (user.isCambioPasswordRequerido()) {
                // Autenticar al usuario para que la sesión quede activa y pueda cambiar la contraseña
                List<GrantedAuthority> authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + user.getRol().name())
                );
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(user.getDni(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authToken);
                HttpSession session = request.getSession(true);
                session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());

                LoginResponse respuesta = new LoginResponse(
                        "CAMBIO_REQUERIDO",
                        "Debe cambiar su contraseña antes de continuar.",
                        null,
                        true
                );
                return ResponseEntity.ok(respuesta);
            }

            List<GrantedAuthority> authorities = Collections.singletonList(
                    new SimpleGrantedAuthority("ROLE_" + user.getRol().name())
            );
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(user.getDni(), null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authToken);
            HttpSession session = request.getSession(true);
            session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
            // Forzar que la sesión se guarde y se envíe la cookie
            request.getSession(true);

            LocalDate fechaNac = user.getFechaNacimiento();
            String mensajeCumple = cumpleañosService.generarMensaje(
                    user.getNombre(), fechaNac, user.getPersonalidad()
            );
            boolean esCumple = mensajeCumple != null;
            if (!esCumple) mensajeCumple = "";

            UsuarioInfo info = new UsuarioInfo(
                    user.getId(), user.getDni(), user.getNombre(), user.getApellido(),
                    user.getRol().name(), user.isCambioPasswordRequerido(),
                    esCumple, mensajeCumple
            );
            LoginResponse respuesta = new LoginResponse(
                    "SUCCESS", "Inicio de sesión correcto", info, user.isCambioPasswordRequerido()
            );

            auditoriaService.registrar(user.getDni(), "LOGIN", "Inicio de sesión exitoso");
            return ResponseEntity.ok(respuesta);
        }

        String mensaje = result.getErrorMessage();
        HttpStatus status = switch (mensaje) {
            case "Usuario no existe" -> HttpStatus.NOT_FOUND;
            case "Usuario bloqueado" -> HttpStatus.FORBIDDEN;
            case "Credenciales incorrectas" -> HttpStatus.UNAUTHORIZED;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        LoginResponse respuesta = new LoginResponse("INVALID", mensaje);
        return ResponseEntity.status(status).body(respuesta);
    }

    // ========== NUEVO: Registro de asistencia del libro físico ==========
    @PostMapping("/operador/registrar-asistencia-libro")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> registrarAsistenciaLibro(@RequestBody Map<String, Object> body) {
        String dniOperador = SecurityContextHolder.getContext().getAuthentication().getName();
        String dniPracticante = (String) body.get("dni");
        String tipo = (String) body.get("tipo"); // ENTRADA o SALIDA
        LocalDate fecha = LocalDate.parse((String) body.get("fecha"));
        String hora = (String) body.get("hora");

        if (!fecha.isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body("Solo se pueden registrar asistencias de días anteriores.");
        }

        Usuario practicante = usuarioRepository.findByDni(dniPracticante).orElse(null);
        if (practicante == null || practicante.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        LocalDateTime fechaHora = LocalDateTime.of(fecha, LocalTime.parse(hora));
        RegistroAsistencia registro = new RegistroAsistencia();
        registro.setUsuario(practicante);
        registro.setFechaHora(fechaHora);
        registro.setTipo(tipo);
        registro.setEstado("REGISTRO_LIBRO");
        registro.setHorasTrabajadas(0);

        // Si es SALIDA, calcular horas con la entrada del mismo día
        if ("SALIDA".equals(tipo)) {
            List<RegistroAsistencia> registrosDia = asistenciaService.obtenerRegistrosDelDia(practicante, fecha);
            Optional<RegistroAsistencia> entradaOpt = registrosDia.stream()
                    .filter(r -> r.getTipo().equals("ENTRADA"))
                    .findFirst();
            if (entradaOpt.isPresent()) {
                RegistroAsistencia entrada = entradaOpt.get();
                long minutos = Duration.between(entrada.getFechaHora(), fechaHora).toMinutes();
                double horas = minutos / 60.0;
                registro.setHorasTrabajadas(horas);
            }
        }

        registroRepo.save(registro);

        // Auditoría detallada
        auditoriaService.registrar(dniOperador, "REGISTRO_LIBRO",
                "Registro del libro físico: " + tipo + " para " + dniPracticante +
                        " en fecha " + fecha + " a las " + hora);

        return ResponseEntity.ok("Asistencia registrada correctamente.");
    }

    // ========== NUEVO: Reducción de horas por fallos ==========
    @PostMapping("/operador/reducir-horas")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> reducirHoras(@RequestBody Map<String, Object> body) {
        String dniOperador = SecurityContextHolder.getContext().getAuthentication().getName();
        String dniPracticante = (String) body.get("dni");
        LocalDate fecha = LocalDate.parse((String) body.get("fecha"));
        String motivo = (String) body.get("motivo");

        Usuario practicante = usuarioRepository.findByDni(dniPracticante).orElse(null);
        if (practicante == null || practicante.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        List<RegistroAsistencia> registros = asistenciaService.obtenerRegistrosDelDia(practicante, fecha);
        if (registros.isEmpty()) {
            return ResponseEntity.badRequest().body("No hay registros para ese día.");
        }

        registroRepo.deleteAll(registros);
        auditoriaService.registrar(dniOperador, "REDUCCION_HORAS",
                "Reducción de horas para " + dniPracticante + " en fecha " + fecha + ". Motivo: " + motivo);

        return ResponseEntity.ok("Horas reducidas correctamente.");
    }

    // ========== ENCUESTA ==========
    @GetMapping("/encuesta/preguntas")
    public ResponseEntity<?> obtenerPreguntas() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        boolean debe = encuestaService.debeRealizarEncuesta(user);
        if (!debe) {
            return ResponseEntity.ok(Collections.singletonMap("debeRealizar", false));
        }

        List<Pregunta> preguntas = encuestaService.obtenerPreguntasParaUsuario(user);
        List<Map<String, Object>> preguntasDTO = new ArrayList<>();
        for (Pregunta p : preguntas) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", p.getId());
            map.put("texto", p.getTexto());
            map.put("tipoRespuesta", p.getTipoRespuesta());
            if (p.getOpciones() != null) {
                map.put("opciones", p.getOpciones());
            }
            preguntasDTO.add(map);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("debeRealizar", true);
        response.put("preguntas", preguntasDTO);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/encuesta/responder")
    public ResponseEntity<String> responderEncuesta(@RequestBody Map<String, String> respuestas) {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        Map<Long, String> respuestasMap = new HashMap<>();
        for (Map.Entry<String, String> entry : respuestas.entrySet()) {
            try {
                Long preguntaId = Long.parseLong(entry.getKey());
                respuestasMap.put(preguntaId, entry.getValue());
            } catch (NumberFormatException ignored) {}
        }
        encuestaService.guardarRespuestas(user, respuestasMap);
        return ResponseEntity.ok("Encuesta completada. ¡Gracias!");
    }

    // ========== RECUPERACIÓN DE CONTRASEÑA ==========
    @PostMapping("/recuperar")
    public ResponseEntity<String> solicitarRecuperacion(@RequestParam String dni, @RequestParam String contacto) {
        try {
            recuperacionService.solicitarRecuperacion(dni, contacto);
            return ResponseEntity.ok("Su solicitud ha sido enviada correctamente al Administrador Principal.");
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/estado-solicitud/{dni}")
    public ResponseEntity<Map<String, Object>> estadoSolicitud(@PathVariable String dni) {
        Optional<SolicitudRecuperacion> ultima = recuperacionService.obtenerUltimaSolicitud(dni);
        if (ultima.isEmpty()) return ResponseEntity.notFound().build();

        SolicitudRecuperacion rec = ultima.get();
        Map<String, Object> resp = new HashMap<>();
        resp.put("estado", rec.getEstado());
        if ("APROBADA".equals(rec.getEstado()) && rec.getPasswordTemporalPlano() != null) {
            resp.put("temporal", rec.getPasswordTemporalPlano());
            resp.put("mensaje", "Su solicitud fue aprobada. Use la contraseña temporal para iniciar sesión.");
        } else if ("RECHAZADA".equals(rec.getEstado())) {
            resp.put("mensaje", "Su solicitud fue rechazada. Contacte al administrador.");
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/cambiar-password")
    public ResponseEntity<String> cambiarPassword(@RequestBody CambioPasswordRequest cpRequest) {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        if (!user.isCambioPasswordRequerido()) {
            return ResponseEntity.ok("CAMBIO_YA_REALIZADO");
        }

        try {
            usuarioService.validarPasswordSegura(cpRequest.getNuevaPassword());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        usuarioService.actualizarPassword(user, cpRequest.getNuevaPassword());
        auditoriaService.registrar(dni, "CAMBIO_PASSWORD", "Cambio de contraseña obligatorio");
        return ResponseEntity.ok("Contraseña actualizada exitosamente.");
    }

    @GetMapping("/admin/solicitudes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<SolicitudRecuperacion>> listarSolicitudesRecuperacion() {
        return ResponseEntity.ok(recuperacionService.listarPendientes());
    }

    @PostMapping("/admin/solicitudes/{id}/aprobar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> aprobarSolicitudRecuperacion(@PathVariable Long id) {
        try {
            String temporal = recuperacionService.aprobarSolicitud(id);
            return ResponseEntity.ok("Solicitud aprobada. Contraseña temporal: " + temporal);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/admin/solicitudes/{id}/rechazar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> rechazarSolicitudRecuperacion(@PathVariable Long id) {
        recuperacionService.rechazarSolicitud(id);
        return ResponseEntity.ok("Solicitud rechazada.");
    }

    // ========== MARCACIÓN ==========
    @PostMapping("/marcar")
    @PreAuthorize("hasRole('PRACTICANTE')")
    public ResponseEntity<String> marcar() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        try {
            RegistroAsistencia registro = asistenciaService.marcar(user);
            return ResponseEntity.ok("Marcación exitosa: " + registro.getTipo() + " - " + registro.getEstado());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/historial")
    public ResponseEntity<List<RegistroAsistencia>> historial() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(asistenciaService.obtenerHistorial(user));
    }

    // ========== HORARIOS ==========
    @PostMapping("/horario")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<String> asignarHorario(@RequestBody HorarioRequest request) {
        Usuario user = usuarioRepository.findByDni(request.getDni()).orElse(null);
        if (user == null || user.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body("El DNI ingresado no pertenece a un practicante.");
        }

        LocalTime entrada = LocalTime.parse(request.getHoraEntrada());
        LocalTime salida = LocalTime.parse(request.getHoraSalida());
        int maxHoras = request.getHorasMaximas();

        HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user)
                .orElseGet(() -> {
                    HorarioUsuario nuevo = new HorarioUsuario();
                    nuevo.setUsuario(user);
                    nuevo.setHoraEntrada(entrada);
                    nuevo.setHoraSalida(salida);
                    nuevo.setHorasMaximas(maxHoras);
                    return nuevo;
                });

        horario.setHoraEntrada(entrada);
        horario.setHoraSalida(salida);
        horario.setHorasMaximas(maxHoras);
        horarioUsuarioRepository.save(horario);
        return ResponseEntity.ok("Horario del practicante actualizado correctamente.");
    }

    // ========== SOLICITUDES ==========
    @PostMapping("/solicitudes")
    @PreAuthorize("hasAnyRole('OPERADOR','ADMIN','RRHH')")
    public ResponseEntity<?> crearSolicitud(@RequestBody SolicitudRequest request) {
        Usuario practicante = usuarioRepository.findByDni(request.getDniPracticante()).orElse(null);
        if (practicante == null || practicante.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body("El DNI ingresado no pertenece a un practicante.");
        }
        try {
            Solicitud nueva = solicitudService.crearSolicitud(
                    practicante, request.getTipo(), request.getMotivo(), request.getFechaSolicitada()
            );
            return ResponseEntity.ok(nueva);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/solicitudes")
    public ResponseEntity<List<Solicitud>> misSolicitudes() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(solicitudService.obtenerSolicitudes(user));
    }

    // ========== REPORTES ==========
    @GetMapping("/reportes/excel/{fecha}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> descargarExcel(@PathVariable String fecha) {
        try {
            LocalDate fechaObj = LocalDate.parse(fecha);
            String dni = SecurityContextHolder.getContext().getAuthentication().getName();
            Usuario user = usuarioRepository.findByDni(dni).orElse(null);
            byte[] excel;
            if (user != null && user.getRol() == Rol.PRACTICANTE) {
                excel = reporteService.generarExcelPorUsuario(fechaObj, dni);
            } else {
                excel = reporteService.generarExcelDiario(fechaObj);
            }
            return ResponseEntity.ok()
                    .header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    .header("Content-Disposition", "attachment; filename=asistencia_" + fecha + ".xlsx")
                    .body(excel);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reportes/pdf/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<byte[]> descargarPdf(@PathVariable String fecha) {
        try {
            LocalDate fechaObj = LocalDate.parse(fecha);
            byte[] pdf = reporteService.generarPdfDiario(fechaObj);
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=asistencia_" + fecha + ".pdf")
                    .body(pdf);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/reportes/asistencias/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<List<RegistroAsistencia>> verAsistenciasDelDia(@PathVariable String fecha) {
        LocalDate fechaObj = LocalDate.parse(fecha);
        return ResponseEntity.ok(reporteService.obtenerRegistrosDelDia(fechaObj));
    }

    @GetMapping("/dashboard/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<DashboardDiario> dashboardDiario(@PathVariable String fecha) {
        LocalDate fechaObj = LocalDate.parse(fecha);
        DashboardDiario dashboard = reporteService.obtenerDashboard(fechaObj);
        return ResponseEntity.ok(dashboard);
    }

    // ========== NUEVO: Tabla de practicantes del día con paginación ==========
    @GetMapping("/dashboard/practicantes/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<Map<String, Object>> obtenerPracticantesDelDia(
            @PathVariable String fecha,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(required = false) String dniBusqueda) {

        LocalDate fechaObj = LocalDate.parse(fecha);
        List<RegistroAsistencia> registros = reporteService.obtenerRegistrosDelDia(fechaObj);

        // Agrupar por usuario
        Map<String, List<RegistroAsistencia>> porUsuario = new HashMap<>();
        for (RegistroAsistencia r : registros) {
            porUsuario.computeIfAbsent(r.getUsuario().getDni(), k -> new ArrayList<>()).add(r);
        }

        // Filtrar por área si el rol es JEFE
        String rol = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .findFirst().get().getAuthority();
        if (rol.contains("JEFE")) {
            String dniJefe = SecurityContextHolder.getContext().getAuthentication().getName();
            Usuario jefe = usuarioRepository.findByDni(dniJefe).orElse(null);
            if (jefe != null && jefe.getArea() != null) {
                porUsuario.entrySet().removeIf(entry -> {
                    Usuario u = usuarioRepository.findByDni(entry.getKey()).orElse(null);
                    return u == null || !jefe.getArea().equals(u.getArea());
                });
            }
        }

        // Filtrar por DNI
        if (dniBusqueda != null && !dniBusqueda.isEmpty()) {
            porUsuario.entrySet().removeIf(entry -> !entry.getKey().equals(dniBusqueda));
        }

        // Preparar datos para la tabla
        List<Map<String, String>> practicantes = new ArrayList<>();
        for (Map.Entry<String, List<RegistroAsistencia>> entry : porUsuario.entrySet()) {
            String dni = entry.getKey();
            Usuario u = usuarioRepository.findByDni(dni).orElse(null);
            if (u == null) continue;
            List<RegistroAsistencia> regs = entry.getValue();
            String horaEntrada = regs.stream().filter(r -> r.getTipo().equals("ENTRADA"))
                    .map(r -> r.getFechaHora().toLocalTime().toString()).findFirst().orElse("-");
            String horaSalida = regs.stream().filter(r -> r.getTipo().equals("SALIDA"))
                    .map(r -> r.getFechaHora().toLocalTime().toString()).findFirst().orElse("-");

            Map<String, String> info = new HashMap<>();
            info.put("apellidos", u.getApellido());
            info.put("nombres", u.getNombre());
            info.put("dni", u.getDni());
            info.put("area", u.getArea() != null ? u.getArea().getNombre() : "Sin área");
            info.put("horaEntrada", horaEntrada);
            info.put("horaSalida", horaSalida);
            practicantes.add(info);
        }

        // Paginación
        int total = practicantes.size();
        int desde = pagina * 5;
        int hasta = Math.min(desde + 5, total);
        List<Map<String, String>> paginaActual = practicantes.subList(desde, hasta);

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("practicantes", paginaActual);
        respuesta.put("pagina", pagina);
        respuesta.put("totalPaginas", (int) Math.ceil((double) total / 5));
        respuesta.put("total", total);

        return ResponseEntity.ok(respuesta);
    }

    // ========== AUDITORÍA ==========
    @GetMapping("/admin/auditoria/{fecha}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditoriaLog>> verLogsDelDia(@PathVariable String fecha) {
        LocalDate fechaObj = LocalDate.parse(fecha);
        return ResponseEntity.ok(auditoriaService.obtenerLogsDelDia(fechaObj));
    }

    @GetMapping("/admin/auditoria/excel/{fecha}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportarAuditoriaAdminExcel(@PathVariable String fecha) {
        try {
            LocalDate fechaObj = LocalDate.parse(fecha);
            List<AuditoriaLog> logs = auditoriaService.obtenerLogsDelDia(fechaObj);
            byte[] excel = generarExcelAuditoria(logs, fechaObj);
            return ResponseEntity.ok()
                    .header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    .header("Content-Disposition", "attachment; filename=auditoria_" + fecha + ".xlsx")
                    .body(excel);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/rrhh/auditoria/{fecha}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<List<AuditoriaLog>> verLogsDelDiaRRHH(@PathVariable String fecha) {
        LocalDate fechaObj = LocalDate.parse(fecha);
        return ResponseEntity.ok(auditoriaService.obtenerLogsDelDiaExcluyendoAdmin(fechaObj));
    }

    @GetMapping("/rrhh/auditoria/excel/{fecha}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<byte[]> exportarAuditoriaRRHHExcel(@PathVariable String fecha) {
        try {
            LocalDate fechaObj = LocalDate.parse(fecha);
            List<AuditoriaLog> logs = auditoriaService.obtenerLogsDelDiaExcluyendoAdmin(fechaObj);
            byte[] excel = generarExcelAuditoria(logs, fechaObj);
            return ResponseEntity.ok()
                    .header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    .header("Content-Disposition", "attachment; filename=auditoria_rrhh_" + fecha + ".xlsx")
                    .body(excel);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private byte[] generarExcelAuditoria(List<AuditoriaLog> logs, LocalDate fecha) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Auditoría " + fecha);
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Fecha/Hora");
        header.createCell(1).setCellValue("DNI");
        header.createCell(2).setCellValue("Acción");
        header.createCell(3).setCellValue("Descripción");
        int rowNum = 1;
        for (AuditoriaLog log : logs) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(log.getFechaHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            row.createCell(1).setCellValue(log.getUsuarioDni() != null ? log.getUsuarioDni() : "Sistema");
            row.createCell(2).setCellValue(log.getAccion());
            row.createCell(3).setCellValue(log.getDetalle() != null ? log.getDetalle() : "");
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        workbook.write(bos);
        workbook.close();
        return bos.toByteArray();
    }

    @GetMapping("/admin/auditoria/usuario/{dni}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditoriaLog>> verLogsPorUsuario(@PathVariable String dni) {
        return ResponseEntity.ok(auditoriaService.obtenerLogsPorUsuario(dni));
    }

    // ========== NOTIFICACIONES ==========
    @GetMapping("/notificaciones")
    public ResponseEntity<Map<String, Object>> obtenerNotificaciones() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(notificacionService.obtenerNotificaciones(user));
    }

    // ========== IA ==========
    @GetMapping("/ia/datos-entrenamiento")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DatosIA>> obtenerDatosEntrenamiento() {
        return ResponseEntity.ok(datosIAService.generarDatosEntrenamiento());
    }

    // ========== NUEVOS ENDPOINTS ==========
    @GetMapping("/resumen-hoy")
    public ResponseEntity<Map<String, Object>> resumenHoy() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();

        LocalDate hoy = LocalDate.now();
        List<RegistroAsistencia> registros = asistenciaService.obtenerRegistrosDelDia(user, hoy);

        double horasTrabajadas = 0;
        boolean entradaRegistrada = false, salidaRegistrada = false;

        RegistroAsistencia entrada = registros.stream().filter(r -> "ENTRADA".equals(r.getTipo())).findFirst().orElse(null);
        RegistroAsistencia salida = registros.stream().filter(r -> "SALIDA".equals(r.getTipo())).findFirst().orElse(null);

        if (entrada != null) entradaRegistrada = true;
        if (salida != null) {
            salidaRegistrada = true;
            horasTrabajadas = salida.getHorasTrabajadas();
        } else if (entrada != null) {
            horasTrabajadas = Duration.between(entrada.getFechaHora(), LocalDateTime.now()).toMinutes() / 60.0;
        }

        HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
        double horasMaximas = horario != null ? horario.getHorasMaximas() : 6;

        Map<String, Object> resumen = new HashMap<>();
        resumen.put("entrada", entradaRegistrada);
        resumen.put("salida", salidaRegistrada);
        resumen.put("horasTrabajadas", Math.round(horasTrabajadas * 10.0) / 10.0);
        resumen.put("horasMaximas", horasMaximas);
        resumen.put("horasRestantes", Math.max(0, Math.round((horasMaximas - horasTrabajadas) * 10.0) / 10.0));
        return ResponseEntity.ok(resumen);
    }

    @GetMapping("/admin/practicante/{dni}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> resumenPracticante(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        long diasAsistidos = registroRepo.countDiasAsistidos(dni);
        Double totalHoras = registroRepo.sumHorasTrabajadas(dni);
        if (totalHoras == null) totalHoras = 0.0;

        Map<String, Object> resp = new HashMap<>();
        resp.put("dni", user.getDni());
        resp.put("nombre", user.getNombre() + " " + user.getApellido());
        resp.put("diasAsistidos", diasAsistidos);
        resp.put("totalHoras", Math.round(totalHoras * 10.0) / 10.0);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/dashboard-general/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<DashboardDiario> dashboardGeneral(@PathVariable String fecha) {
        return ResponseEntity.ok(dashboardService.obtenerDashboardGeneral(LocalDate.parse(fecha)));
    }

    @GetMapping("/dashboard-area/{fecha}")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<DashboardDiario> dashboardArea(@PathVariable String fecha) {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario jefe = usuarioRepository.findByDni(dni).orElse(null);
        if (jefe == null || jefe.getArea() == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(dashboardService.obtenerDashboardPorArea(LocalDate.parse(fecha), jefe.getArea().getNombre()));
    }

    @GetMapping("/practicante/buscar/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','JEFE','OPERADOR')")
    public ResponseEntity<Map<String, Object>> buscarPracticante(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null || user.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "El DNI no pertenece a un practicante."));
        }

        String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().findFirst().get().getAuthority();
        if (rolSolicitante.contains("JEFE")) {
            String dniJefe = SecurityContextHolder.getContext().getAuthentication().getName();
            Usuario jefe = usuarioRepository.findByDni(dniJefe).orElse(null);
            if (jefe == null || jefe.getArea() == null || !jefe.getArea().equals(user.getArea())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("error", "No tiene permiso para ver este practicante."));
            }
        }

        return ResponseEntity.ok(dashboardService.resumenPracticante(dni));
    }

    @GetMapping("/areas")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<List<Area>> listarAreas() {
        return ResponseEntity.ok(areaRepository.findAll());
    }

    @GetMapping("/practicante/datos/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<Map<String, Object>> obtenerDatosPracticante(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null || user.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "El DNI no pertenece a un practicante."));
        }

        HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
        Map<String, Object> resp = new HashMap<>();
        resp.put("dni", user.getDni());
        resp.put("nombre", user.getNombre());
        resp.put("apellido", user.getApellido());
        resp.put("correo", user.getCorreo());
        resp.put("areaId", user.getArea() != null ? user.getArea().getId() : null);
        resp.put("areaNombre", user.getArea() != null ? user.getArea().getNombre() : "Sin área");
        resp.put("horasContrato", horario != null ? horario.getHorasContrato() : 360);
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/actualizar-practicante")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<String> actualizarPracticante(@RequestBody Map<String, Object> body) {
        String dniObjetivo = (String) body.get("dni");
        String nombre = (String) body.get("nombre");
        String apellido = (String) body.get("apellido");
        String correo = (String) body.get("correo");
        Long areaId = body.get("areaId") != null ? Long.parseLong(body.get("areaId").toString()) : null;
        Double horasContrato = body.get("horasContrato") != null ? Double.parseDouble(body.get("horasContrato").toString()) : null;

        String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().findFirst().get().getAuthority();
        String dniSolicitante = SecurityContextHolder.getContext().getAuthentication().getName();

        Usuario usuario = usuarioRepository.findByDni(dniObjetivo).orElse(null);
        if (usuario == null || usuario.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        if (rolSolicitante.contains("ADMIN") || rolSolicitante.contains("RRHH")) {
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setCorreo(correo);
            if (areaId != null) {
                Area area = areaRepository.findById(areaId).orElse(null);
                usuario.setArea(area);
            }
            usuarioRepository.save(usuario);

            if (horasContrato != null) {
                HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(usuario).orElse(null);
                if (horario == null) {
                    horario = new HorarioUsuario();
                    horario.setUsuario(usuario);
                    horario.setHoraEntrada(LocalTime.of(8, 0));
                    horario.setHoraSalida(LocalTime.of(14, 0));
                    horario.setHorasMaximas(6);
                }
                horario.setHorasContrato(horasContrato);
                horarioUsuarioRepository.save(horario);
            }
            auditoriaService.registrar(dniSolicitante, "ACTUALIZACION_DATOS", "Actualizados datos de " + dniObjetivo);
            return ResponseEntity.ok("Datos actualizados correctamente.");
        } else {
            Solicitud solicitud = new Solicitud();
            solicitud.setUsuario(usuario);
            solicitud.setTipo("ACTUALIZACION_DATOS");
            solicitud.setMotivo("Solicitud de actualización de datos: " + body.toString());
            solicitud.setFechaSolicitada(LocalDate.now());
            solicitud.setEstado("PENDIENTE");
            solicitudService.guardar(solicitud);
            return ResponseEntity.ok("Solicitud de actualización enviada para aprobación.");
        }
    }

    @PutMapping("/actualizar-usuario")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> actualizarUsuario(@RequestBody Map<String, Object> body) {
        String dniAdmin = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario admin = usuarioRepository.findByDni(dniAdmin).orElse(null);

        String passwordAdmin = (String) body.get("passwordAdmin");
        if (admin == null || !passwordEncoder.matches(passwordAdmin, admin.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Contraseña de administrador incorrecta.");
        }

        String dniObjetivo = (String) body.get("dni");
        String nombre = (String) body.get("nombre");
        String apellido = (String) body.get("apellido");
        String correo = (String) body.get("correo");
        String nuevoRol = (String) body.get("rol");
        Long areaId = body.get("areaId") != null ? Long.parseLong(body.get("areaId").toString()) : null;
        Double horasContrato = body.get("horasContrato") != null ? Double.parseDouble(body.get("horasContrato").toString()) : null;

        Usuario usuario = usuarioRepository.findByDni(dniObjetivo).orElse(null);
        if (usuario == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        if (nuevoRol != null && !nuevoRol.isEmpty()) usuario.setRol(Rol.valueOf(nuevoRol));
        if (areaId != null) {
            Area area = areaRepository.findById(areaId).orElse(null);
            usuario.setArea(area);
        }
        usuarioRepository.save(usuario);

        if (horasContrato != null && usuario.getRol() == Rol.PRACTICANTE) {
            HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(usuario).orElse(null);
            if (horario == null) {
                horario = new HorarioUsuario();
                horario.setUsuario(usuario);
                horario.setHoraEntrada(LocalTime.of(8, 0));
                horario.setHoraSalida(LocalTime.of(14, 0));
                horario.setHorasMaximas(6);
            }
            horario.setHorasContrato(horasContrato);
            horarioUsuarioRepository.save(horario);
        }

        auditoriaService.registrar(dniAdmin, "ACTUALIZACION_USUARIO", "Admin actualizó datos de " + dniObjetivo);
        return ResponseEntity.ok("Datos del usuario actualizados correctamente.");
    }

    @GetMapping("/usuario/datos/{dni}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> obtenerDatosUsuario(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("dni", user.getDni());
        resp.put("nombre", user.getNombre());
        resp.put("apellido", user.getApellido());
        resp.put("correo", user.getCorreo());
        resp.put("rol", user.getRol().name());
        resp.put("areaId", user.getArea() != null ? user.getArea().getId() : null);

        if (user.getRol() == Rol.PRACTICANTE) {
            HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
            resp.put("horasContrato", horario != null ? horario.getHorasContrato() : 360);
        }

        return ResponseEntity.ok(resp);
    }

    @GetMapping("/mi-progreso")
    public ResponseEntity<Map<String, Object>> miProgreso() {
        String dni = SecurityContextHolder.getContext().getAuthentication().getName();
        Usuario user = usuarioRepository.findByDni(dni).orElse(null);
        if (user == null) return ResponseEntity.badRequest().build();

        HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
        double horasTotal = (horario != null && horario.getHorasContrato() != null) ? horario.getHorasContrato() : 360;
        Double horasAcumuladas = registroRepo.sumHorasTrabajadas(dni);
        if (horasAcumuladas == null) horasAcumuladas = 0.0;

        Map<String, Object> resp = new HashMap<>();
        resp.put("horasTotal", horasTotal);
        resp.put("horasTrabajadas", Math.round(horasAcumuladas * 10.0) / 10.0);
        resp.put("horasRestantes", Math.max(0, Math.round((horasTotal - horasAcumuladas) * 10.0) / 10.0));

        // Mensaje personalizado según personalidad
        String personalidad = user.getPersonalidad();
        int porcentaje = (int) Math.round((horasAcumuladas / horasTotal) * 100);
        String mensaje = "";
        if (personalidad == null) personalidad = "";

        if (porcentaje >= 100) {
            mensaje = "¡Felicitaciones, has completado tus prácticas! Ahora inicia tu proceso presencial.";
        } else if (porcentaje >= 80) {
            if (personalidad.contains("Reflexivo")) mensaje = "Estás a poco de la meta. Analiza lo que has logrado.";
            else if (personalidad.contains("Enérgico")) mensaje = "¡Ya casi! Tu energía te llevará al final.";
            else mensaje = "¡Muy cerca! Mantén el ritmo.";
        } else if (porcentaje >= 50) {
            if (personalidad.contains("Reflexivo")) mensaje = "Vas por buen camino, con calma y profundidad.";
            else if (personalidad.contains("Equilibrado")) mensaje = "La constancia es tu mejor aliada.";
            else mensaje = "¡Ánimo, cada día suma!";
        } else {
            if (personalidad.contains("Enérgico")) mensaje = "¡Tu energía es contagiosa, cada día cuenta!";
            else mensaje = "Cada día de práctica te acerca a tu meta.";
        }
        resp.put("mensaje", mensaje);

        return ResponseEntity.ok(resp);
    }
}