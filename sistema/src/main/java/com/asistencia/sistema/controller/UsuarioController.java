package com.asistencia.sistema.controller;

import com.asistencia.sistema.dto.*;
import com.asistencia.sistema.model.*;
import com.asistencia.sistema.repository.*;
import com.asistencia.sistema.service.*;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import jakarta.persistence.EntityManager;

import java.io.ByteArrayOutputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;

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
    @Autowired private HorarioSemanalRepository horarioSemanalRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private TotpService totpService;

    // Mapas temporales para tokens de configuración y verificación 2FA
    private final Map<String, Long> setupTokens = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Long> preTokens = new java.util.concurrent.ConcurrentHashMap<>();

    // NUEVAS INYECCIONES PARA CERTIFICADOS
    @Autowired private CertificadoService certificadoService;
    @Autowired private CertificadosEmitidosRepository certificadosEmitidosRepository;
    @Value("${firmaperu.pdf-firmados-dir}")
    private String pdfFirmadosDir;
    @Value("${firmaperu.pdf-dir}")
    private String pdfDir;
    @Autowired private EmailService emailService;

    // ========== CREAR USUARIO (admin y rrhh) ==========
    @PostMapping("/crear")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<?> crearUsuario(@RequestBody Usuario usuario) {
        if (usuarioRepository.findByDniAndRol(usuario.getDni(), usuario.getRol()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body("El DNI " + usuario.getDni() + " ya está registrado con el rol " + usuario.getRol() + ".");
        }
        try {
            // El campo sexo ya viene en el objeto Usuario, se guarda automáticamente
            Usuario nuevo = usuarioService.guardar(usuario);
            return ResponseEntity.ok(nuevo);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // ========== CREAR PRACTICANTE ==========
    @PostMapping("/crear-practicante")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<?> crearPracticante(@RequestBody Usuario usuario) {
        if (usuarioRepository.findByDniAndRol(usuario.getDni(), Rol.PRACTICANTE).isPresent()) {
            return ResponseEntity.badRequest()
                    .body("El DNI " + usuario.getDni() + " ya está registrado como Practicante. Si necesita modificar datos, use 'Actualizar Datos Practicante'.");
        }
        usuario.setRol(Rol.PRACTICANTE);
        // El campo sexo ya viene en el objeto Usuario, se guarda automáticamente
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
    public ResponseEntity<?> login(
            @RequestBody LoginRequest loginReq,
            HttpServletRequest request,
            HttpServletResponse response) {

        LoginResult result = usuarioService.login(loginReq.getDni(), loginReq.getPassword());

        if (result.isSuccess()) {
            Usuario user = result.getUsuario();

            if (user.isCambioPasswordRequerido()) {
                List<GrantedAuthority> authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + user.getRol().name())
                );
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(user.getId().toString(), null, authorities);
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

            // ========== VERIFICACIÓN DE AUTENTICACIÓN EN DOS PASOS (2FA) ==========
            // Si no tiene clave secreta configurada o no ha confirmado la activación,
            // se le fuerza a realizar la configuración inicial.
            if (user.getSecreto2fa() == null || user.getUsando2fa() == null || !user.getUsando2fa()) {
                String setupToken = UUID.randomUUID().toString();
                setupTokens.put(setupToken, user.getId());
                Map<String, Object> resp = new HashMap<>();
                resp.put("status", "2FA_SETUP_REQUIRED");
                resp.put("setupToken", setupToken);
                resp.put("mensaje", "Debe configurar la autenticación en dos pasos.");
                return ResponseEntity.ok(resp);
            }

            // Si tiene el 2FA activo, se solicita el código de verificación
            if (user.getUsando2fa()) {
                String preToken = UUID.randomUUID().toString();
                preTokens.put(preToken, user.getId());
                Map<String, Object> resp = new HashMap<>();
                resp.put("status", "2FA_REQUIRED");
                resp.put("preToken", preToken);
                resp.put("mensaje", "Ingrese el código de su autenticador.");
                return ResponseEntity.ok(resp);
            }

            // Si no tiene 2FA activo (solo podría llegar aquí si usando2fa==false pero secreto no nulo, lo que no debería ocurrir
            // porque antes ya lo capturamos; de todas formas, se procede como inicio normal por si acaso)
            List<GrantedAuthority> authorities = Collections.singletonList(
                    new SimpleGrantedAuthority("ROLE_" + user.getRol().name())
            );
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(user.getId().toString(), null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authToken);
            HttpSession session = request.getSession(true);
            session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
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

    // ========== ENDPOINTS PARA 2FA ==========

    /**
     * Configura el 2FA: genera una clave secreta y la devuelve para que el usuario la ingrese en Google Authenticator.
     */
    @PostMapping("/configurar-2fa")
    public ResponseEntity<?> configurar2FA(@RequestBody Map<String, String> body) {
        String setupToken = body.get("setupToken");
        if (setupToken == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token de configuración requerido."));
        }
        // FIX 2026-07-09: antes se hacía setupTokens.remove(setupToken) aquí, lo cual
        // consumía el token en este paso. Como el frontend reutiliza el MISMO setupToken
        // en la llamada posterior a /confirmar-2fa-setup, ese segundo paso siempre
        // fallaba con "Token inválido o expirado" (el token ya no existía en el mapa).
        // Ahora solo se consulta (get), y quien realmente lo consume es
        // confirmarSetup2FA, una vez validado el código TOTP.
        Long userId = setupTokens.get(setupToken);
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token inválido o expirado."));
        }

        Usuario user = usuarioRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Usuario no encontrado."));
        }

        String secretoPlano = totpService.generarSecreto();
        String secretoEncriptado = totpService.encriptarSecreto(secretoPlano);

        user.setSecreto2fa(secretoEncriptado);
        // Aún no activamos usando2fa, esperamos confirmación
        usuarioRepository.save(user);

        // Devolver la clave secreta y el nombre de cuenta para el autenticador
        Map<String, Object> resp = new HashMap<>();
        resp.put("secreto", secretoPlano);
        resp.put("accountName", totpService.generarAccountName(user.getCorreo()));
        return ResponseEntity.ok(resp);
    }

    /**
     * Confirma la configuración del 2FA validando un código temporal.
     */
    @PostMapping("/confirmar-2fa-setup")
    public ResponseEntity<?> confirmarSetup2FA(@RequestBody Map<String, String> body) {
        String setupToken = body.get("setupToken");
        String codigo = body.get("codigo");
        if (setupToken == null || codigo == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "setupToken y codigo son requeridos."));
        }
        // No eliminamos el token de inmediato para permitir reintentos si el código es incorrecto
        Long userId = setupTokens.get(setupToken);
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token inválido o expirado."));
        }

        Usuario user = usuarioRepository.findById(userId).orElse(null);
        if (user == null || user.getSecreto2fa() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Usuario no encontrado o 2FA no inicializado."));
        }

        String secretoPlano = totpService.desencriptarSecreto(user.getSecreto2fa());
        if (!totpService.verificarCodigo(secretoPlano, codigo)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Código incorrecto."));
        }

        // Código válido → Activar 2FA
        user.setUsando2fa(true);
        usuarioRepository.save(user);

        // Invalidar el token de configuración
        setupTokens.remove(setupToken);

        return ResponseEntity.ok(Map.of("mensaje", "2FA configurado exitosamente. Inicie sesión de nuevo."));
    }

    /**
     * Verifica el código 2FA durante el inicio de sesión.
     */
    @PostMapping("/verificar-2fa")
    public ResponseEntity<?> verificar2FA(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String preToken = body.get("preToken");
        String codigo = body.get("codigo");
        if (preToken == null || codigo == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "preToken y codigo son requeridos."));
        }
        Long userId = preTokens.remove(preToken);
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Token inválido o expirado."));
        }

        Usuario user = usuarioRepository.findById(userId).orElse(null);
        if (user == null || user.getSecreto2fa() == null || !user.getUsando2fa()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Usuario no válido o 2FA no activo."));
        }

        String secretoPlano = totpService.desencriptarSecreto(user.getSecreto2fa());
        if (!totpService.verificarCodigo(secretoPlano, codigo)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Código incorrecto."));
        }

        // Código correcto: crear sesión y devolver datos de usuario (igual que en login exitoso)
        List<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + user.getRol().name())
        );
        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(user.getId().toString(), null, authorities);

        SecurityContextHolder.getContext().setAuthentication(authToken);
        HttpSession session = request.getSession(true);
        session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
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

        auditoriaService.registrar(user.getDni(), "LOGIN 2FA", "Inicio de sesión con verificación en dos pasos exitoso");
        return ResponseEntity.ok(respuesta);
    }

    // ========== REGISTRO DE ASISTENCIA DEL LIBRO FÍSICO ==========
    @PostMapping("/operador/registrar-asistencia-libro")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> registrarAsistenciaLibro(@RequestBody Map<String, Object> body) {
        Usuario operadorSesion = resolverUsuarioSesion();
        if (operadorSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniOperador = operadorSesion.getDni();
        String dniPracticante = (String) body.get("dni");
        String tipo = (String) body.get("tipo");
        LocalDate fecha = LocalDate.parse((String) body.get("fecha"));
        String hora = (String) body.get("hora");

        if (fecha.isAfter(LocalDate.now())) {
            return ResponseEntity.badRequest().body("No se pueden registrar asistencias de fechas futuras.");
        }

        Usuario practicante = usuarioRepository.findByDniAndRol(dniPracticante, Rol.PRACTICANTE).orElse(null);
        if (practicante == null) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        List<RegistroAsistencia> registrosDia = asistenciaService.obtenerRegistrosDelDia(practicante, fecha);
        boolean existeMismoTipo = registrosDia.stream().anyMatch(r -> r.getTipo().equals(tipo));
        if (existeMismoTipo) {
            return ResponseEntity.badRequest().body("Ya existe un registro de tipo " + tipo + " para esta fecha. No se puede duplicar.");
        }

        LocalDateTime fechaHora = LocalDateTime.of(fecha, LocalTime.parse(hora));
        RegistroAsistencia registro = new RegistroAsistencia();
        registro.setUsuario(practicante);
        registro.setFechaHora(fechaHora);
        registro.setTipo(tipo);
        registro.setEstado("REGISTRO LIBRO");
        registro.setHorasTrabajadas(0);

        if ("SALIDA".equals(tipo)) {
            Optional<RegistroAsistencia> entradaOpt = registrosDia.stream()
                    .filter(r -> r.getTipo().equals("ENTRADA"))
                    .max(Comparator.comparing(RegistroAsistencia::getFechaHora));
            if (entradaOpt.isPresent()) {
                RegistroAsistencia entrada = entradaOpt.get();
                long minutos = Duration.between(entrada.getFechaHora(), fechaHora).toMinutes();
                double horas = minutos / 60.0;
                registro.setHorasTrabajadas(horas);
            }
        }

        registroRepo.save(registro);

        auditoriaService.registrar(dniOperador, "REGISTRO LIBRO",
                "Registro del libro físico: " + tipo + " para " + dniPracticante +
                        " en fecha " + fecha + " a las " + hora);

        verificarYLimpiarValidaciones(practicante);

        return ResponseEntity.ok("Asistencia registrada correctamente.");
    }

    // ========== REDUCCIÓN DE HORAS POR FALLOS ==========
    @PostMapping("/operador/reducir-horas")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> reducirHoras(@RequestBody Map<String, Object> body) {
        Usuario operadorSesion = resolverUsuarioSesion();
        if (operadorSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniOperador = operadorSesion.getDni();
        String dniPracticante = (String) body.get("dni");
        LocalDate fecha = LocalDate.parse((String) body.get("fecha"));
        String motivo = (String) body.get("motivo");

        Usuario practicante = usuarioRepository.findByDniAndRol(dniPracticante, Rol.PRACTICANTE).orElse(null);
        if (practicante == null) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        List<RegistroAsistencia> registros = asistenciaService.obtenerRegistrosDelDia(practicante, fecha);
        if (registros.isEmpty()) {
            return ResponseEntity.badRequest().body("No hay registros para ese día.");
        }

        registroRepo.deleteAll(registros);
        auditoriaService.registrar(dniOperador, "REDUCCION HORAS",
                "Reducción de horas para " + dniPracticante + " en fecha " + fecha + ". Motivo: " + motivo);

        verificarYLimpiarValidaciones(practicante);

        return ResponseEntity.ok("Horas reducidas correctamente.");
    }

    // ========== ENCUESTA ==========
    @GetMapping("/encuesta/preguntas")
    public ResponseEntity<?> obtenerPreguntas() {
        Usuario user = resolverUsuarioSesion();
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
        Usuario user = resolverUsuarioSesion();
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
    public ResponseEntity<String> solicitarRecuperacion(@RequestParam String dni, @RequestParam String contacto,
                                                        @RequestParam String rol) {
        try {
            Rol rolEnum;
            try {
                rolEnum = Rol.valueOf(rol);
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body("Rol inválido.");
            }
            recuperacionService.solicitarRecuperacion(dni, contacto, rolEnum);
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
        Usuario user = resolverUsuarioSesion();
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dni = user.getDni();

        if (!user.isCambioPasswordRequerido()) {
            return ResponseEntity.ok("CAMBIO YA REALIZADO");
        }

        try {
            usuarioService.validarPasswordSegura(cpRequest.getNuevaPassword());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        usuarioService.actualizarPassword(user, cpRequest.getNuevaPassword());
        auditoriaService.registrar(dni, "CAMBIO PASSWORD", "Cambio de contraseña obligatorio");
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
        Usuario user = resolverUsuarioSesion();
        if (user == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(user);
        if (progreso.isCompleto()) {
            return ResponseEntity.badRequest()
                    .body("¡Usted ya ha completado su proceso de prácticas! Ya no es necesaria la marcación.");
        }

        LocalDate hoy = LocalDate.now();
        List<RegistroAsistencia> registrosHoy = asistenciaService.obtenerRegistrosDelDia(user, hoy)
                .stream()
                .filter(r -> !"REGISTRO LIBRO".equals(r.getEstado()))
                .collect(Collectors.toList());
        boolean hayEntradaNormal = registrosHoy.stream().anyMatch(r -> "ENTRADA".equals(r.getTipo()));
        boolean haySalidaNormal = registrosHoy.stream().anyMatch(r -> "SALIDA".equals(r.getTipo()));
        if (hayEntradaNormal && haySalidaNormal) {
            return ResponseEntity.badRequest().body("Ya ha completado su jornada el día de hoy.");
        }

        try {
            RegistroAsistencia registro = asistenciaService.marcar(user);
            return ResponseEntity.ok("Marcación exitosa: " + registro.getTipo() + " - " + registro.getEstado());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/historial")
    public ResponseEntity<List<RegistroAsistencia>> historial() {
        Usuario user = resolverUsuarioSesion();
        if (user == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(asistenciaService.obtenerHistorial(user));
    }

    // ========== HORARIOS ==========
    @PostMapping("/horario")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<String> asignarHorario(@RequestBody HorarioRequest request) {
        Usuario user = usuarioRepository.findByDniAndRol(request.getDni(), Rol.PRACTICANTE).orElse(null);
        if (user == null) {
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
        Usuario solicitanteSesion = resolverUsuarioSesion();
        if (solicitanteSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniSolicitante = solicitanteSesion.getDni();
        Usuario practicante = usuarioRepository.findByDniAndRol(request.getDniPracticante(), Rol.PRACTICANTE).orElse(null);
        if (practicante == null) {
            return ResponseEntity.badRequest().body("El DNI ingresado no pertenece a un practicante.");
        }

        Solicitud nueva = solicitudService.crearSolicitud(
                practicante, request.getTipo(), request.getMotivo(), request.getFechaSolicitada()
        );

        String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().findFirst().get().getAuthority();
        if (rolSolicitante.contains("OPERADOR")) {
            nueva.setEstado("EVIDENCIA");
            solicitudService.guardar(nueva);
            auditoriaService.registrar(dniSolicitante, "EVIDENCIA SOLICITUD",
                    "Evidencia de solicitud de " + request.getTipo() + " para " + request.getDniPracticante());
            return ResponseEntity.ok("Solicitud validada correctamente, queda registro en auditoría.");
        } else {
            nueva.setEstado("PENDIENTE");
            solicitudService.guardar(nueva);
            return ResponseEntity.ok(nueva);
        }
    }

    @GetMapping("/solicitudes")
    public ResponseEntity<List<Solicitud>> misSolicitudes() {
        Usuario user = resolverUsuarioSesion();
        if (user == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(solicitudService.obtenerSolicitudes(user));
    }

    // ========== REPORTES ==========
    @GetMapping("/reportes/excel/{fecha}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> descargarExcel(@PathVariable String fecha) {
        try {
            LocalDate fechaObj = LocalDate.parse(fecha);
            Usuario usuarioSesion = resolverUsuarioSesion();
            byte[] excel;
            if (usuarioSesion != null && usuarioSesion.getRol() == Rol.PRACTICANTE) {
                excel = reporteService.generarExcelPorUsuario(fechaObj, usuarioSesion.getDni());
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

    @GetMapping("/dashboard/practicantes/{fecha}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR','JEFE')")
    public ResponseEntity<Map<String, Object>> obtenerPracticantesDelDia(
            @PathVariable String fecha,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(required = false) String dniBusqueda) {

        LocalDate fechaObj = LocalDate.parse(fecha);
        List<RegistroAsistencia> registros = reporteService.obtenerRegistrosDelDia(fechaObj);

        Map<String, List<RegistroAsistencia>> porUsuario = new HashMap<>();
        for (RegistroAsistencia r : registros) {
            porUsuario.computeIfAbsent(r.getUsuario().getDni(), k -> new ArrayList<>()).add(r);
        }

        String rol = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .findFirst().get().getAuthority();
        if (rol.contains("JEFE")) {
            Usuario jefe = resolverUsuarioSesion();
            if (jefe != null) {
                if (jefe.getArea() != null) {
                    porUsuario.entrySet().removeIf(entry -> {
                        Usuario u = usuarioRepository.findByDniAndRol(entry.getKey(), Rol.PRACTICANTE).orElse(null);
                        return u == null || !jefe.getArea().equals(u.getArea());
                    });
                }
            }
        }

        if (dniBusqueda != null && !dniBusqueda.isEmpty()) {
            porUsuario.entrySet().removeIf(entry -> !entry.getKey().equals(dniBusqueda));
        }

        List<Map<String, String>> practicantes = new ArrayList<>();
        for (Map.Entry<String, List<RegistroAsistencia>> entry : porUsuario.entrySet()) {
            String dni = entry.getKey();
            Usuario u = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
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

        int total = practicantes.size();
        int desde = Math.min(pagina * 5, total);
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

    @GetMapping("/rrhh/auditoria/usuario/{dni}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<List<AuditoriaLog>> verLogsPorUsuarioRRHH(@PathVariable String dni) {
        List<AuditoriaLog> logs = auditoriaService.obtenerLogsPorUsuario(dni);
        List<String> adminDnis = usuarioRepository.findByRol(Rol.ADMIN).stream()
                .map(Usuario::getDni).collect(Collectors.toList());
        List<AuditoriaLog> filtrados = logs.stream()
                .filter(log -> !adminDnis.contains(log.getUsuarioDni()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(filtrados);
    }

    // ========== NOTIFICACIONES ==========
    @GetMapping("/notificaciones")
    public ResponseEntity<Map<String, Object>> obtenerNotificaciones() {
        Usuario user = resolverUsuarioSesion();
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
        Usuario user = resolverUsuarioSesion();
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
        Usuario user = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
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
        Usuario jefe = resolverUsuarioSesion();
        if (jefe == null) return ResponseEntity.badRequest().build();
        if (jefe.getArea() == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(dashboardService.obtenerDashboardPorArea(LocalDate.parse(fecha), jefe.getArea().getNombre()));
    }

    @GetMapping("/practicante/buscar/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','JEFE','OPERADOR')")
    public ResponseEntity<Map<String, Object>> buscarPracticante(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (user == null) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "El DNI no pertenece a un practicante."));
        }

        String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().findFirst().get().getAuthority();
        if (rolSolicitante.contains("JEFE")) {
            Usuario jefe = resolverUsuarioSesion();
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
    public ResponseEntity<?> obtenerDatosPracticante(@PathVariable String dni) {
        Usuario user = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Collections.singletonMap("error", "El DNI no está registrado como Practicante."));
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
        resp.put("carrera", user.getCarrera());
        resp.put("universidad", user.getUniversidad());
        resp.put("fechaNacimiento", user.getFechaNacimiento() != null ? user.getFechaNacimiento().toString() : "");
        resp.put("sexo", user.getSexo());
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
        String carrera = (String) body.get("carrera");
        String universidad = (String) body.get("universidad");
        String fechaNacimientoStr = (String) body.get("fechaNacimiento");
        LocalDate fechaNacimiento = null;
        if (fechaNacimientoStr != null && !fechaNacimientoStr.trim().isEmpty()) {
            try {
                fechaNacimiento = LocalDate.parse(fechaNacimientoStr);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("Formato de fecha de nacimiento inválido.");
            }
        }
        String sexo = (String) body.get("sexo");

        String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().findFirst().get().getAuthority();
        Usuario solicitanteSesion = resolverUsuarioSesion();
        if (solicitanteSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniSolicitante = solicitanteSesion.getDni();

        Usuario usuario = usuarioRepository.findByDniAndRol(dniObjetivo, Rol.PRACTICANTE).orElse(null);
        if (usuario == null) {
            return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
        }

        if (rolSolicitante.contains("ADMIN") || rolSolicitante.contains("RRHH") || rolSolicitante.contains("OPERADOR")) {
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setCorreo(correo);
            usuario.setCarrera(carrera);
            usuario.setUniversidad(universidad);
            usuario.setFechaNacimiento(fechaNacimiento);
            if (sexo != null && !sexo.trim().isEmpty()) {
                usuario.setSexo(sexo.trim());
            }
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
                verificarYLimpiarValidaciones(usuario);
            }
            auditoriaService.registrar(dniSolicitante, "ACTUALIZACION DATOS",
                    "Actualizados datos de " + dniObjetivo + " por " + rolSolicitante);
            return ResponseEntity.ok("Datos actualizados correctamente. Se registró su acción en auditoría para posterior revisión.");
        } else {
            Solicitud solicitud = new Solicitud();
            solicitud.setUsuario(usuario);
            solicitud.setTipo("ACTUALIZACION DATOS");
            solicitud.setMotivo("Solicitud de actualización de datos: " + body.toString());
            solicitud.setFechaSolicitada(LocalDate.now());
            solicitud.setEstado("PENDIENTE");
            solicitudService.guardar(solicitud);
            return ResponseEntity.ok("Solicitud de actualización enviada para aprobación.");
        }
    }

    // ========== ACTUALIZAR USUARIO (admin y rrhh) ==========
    @PutMapping("/actualizar-usuario")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<String> actualizarUsuario(@RequestBody Map<String, Object> body) {
        Usuario solicitante = resolverUsuarioSesion();
        if (solicitante == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Usuario no encontrado.");
        String dniSolicitante = solicitante.getDni();

        String passwordSolicitante = (String) body.get("passwordAdmin");
        if (!passwordEncoder.matches(passwordSolicitante, solicitante.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("CONTRASEÑA INCORRECTA");
        }

        String dniObjetivo = (String) body.get("dni");
        String nombre = (String) body.get("nombre");
        String apellido = (String) body.get("apellido");
        String correo = (String) body.get("correo");
        String nuevoRol = (String) body.get("rol");
        Long areaId = body.get("areaId") != null ? Long.parseLong(body.get("areaId").toString()) : null;
        String carrera = (String) body.get("carrera");
        String universidad = (String) body.get("universidad");
        String fechaNacimientoStr = (String) body.get("fechaNacimiento");
        LocalDate fechaNacimiento = null;
        if (fechaNacimientoStr != null && !fechaNacimientoStr.trim().isEmpty()) {
            try {
                fechaNacimiento = LocalDate.parse(fechaNacimientoStr);
            } catch (Exception e) {
                return ResponseEntity.badRequest().body("Formato de fecha de nacimiento inválido.");
            }
        }
        String sexo = (String) body.get("sexo");

        Object idObj = body.get("id");
        if (idObj == null) {
            return ResponseEntity.badRequest().body("Falta el identificador del usuario a actualizar (id).");
        }
        Long idObjetivo;
        try {
            idObjetivo = Long.parseLong(idObj.toString());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Identificador de usuario inválido.");
        }
        Usuario usuario = usuarioRepository.findById(idObjetivo).orElse(null);
        if (usuario == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");

        Double horasContrato = null;
        boolean enviaronHoras = body.get("horasContrato") != null && !body.get("horasContrato").toString().trim().isEmpty();
        if (usuario.getRol() == Rol.PRACTICANTE && enviaronHoras) {
            try {
                horasContrato = Double.parseDouble(body.get("horasContrato").toString());
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("El valor de horas de contrato no es válido.");
            }
        }

        boolean mismoNombre = java.util.Objects.equals(nombre, usuario.getNombre());
        boolean mismoApellido = java.util.Objects.equals(apellido, usuario.getApellido());
        boolean mismoCorreo = java.util.Objects.equals(correo, usuario.getCorreo());
        boolean mismoRol = nuevoRol != null && nuevoRol.equals(usuario.getRol().name());
        boolean mismaArea = (areaId == null && usuario.getArea() == null) ||
                (areaId != null && usuario.getArea() != null && areaId.equals(usuario.getArea().getId()));
        boolean mismaFechaNac = (fechaNacimiento == null && usuario.getFechaNacimiento() == null) ||
                (fechaNacimiento != null && fechaNacimiento.equals(usuario.getFechaNacimiento()));
        boolean mismoSexo = (sexo == null && usuario.getSexo() == null) ||
                (sexo != null && sexo.equals(usuario.getSexo()));

        boolean mismasHoras = true;
        if (usuario.getRol() == Rol.PRACTICANTE && horasContrato != null) {
            HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(usuario).orElse(null);
            double actual = horario != null ? horario.getHorasContrato() : 360;
            mismasHoras = Math.abs(actual - horasContrato) < 0.01;
        }

        if (mismoNombre && mismoApellido && mismoCorreo && mismoRol && mismaArea && mismasHoras && mismaFechaNac && mismoSexo) {
            return ResponseEntity.badRequest().body("SON LOS MISMOS DATOS, NO ES NECESARIO ACTUALIZAR");
        }

        if (nombre != null && !nombre.trim().isEmpty()) usuario.setNombre(nombre);
        if (apellido != null && !apellido.trim().isEmpty()) usuario.setApellido(apellido);
        if (correo != null && !correo.trim().isEmpty()) usuario.setCorreo(correo);
        if (nuevoRol != null && !nuevoRol.isEmpty()) usuario.setRol(Rol.valueOf(nuevoRol));
        if (areaId != null) {
            Area area = areaRepository.findById(areaId).orElse(null);
            usuario.setArea(area);
        }
        if (carrera != null) usuario.setCarrera(carrera);
        if (universidad != null) usuario.setUniversidad(universidad);
        if (fechaNacimientoStr != null && !fechaNacimientoStr.trim().isEmpty()) usuario.setFechaNacimiento(fechaNacimiento);
        if (sexo != null && !sexo.trim().isEmpty()) {
            usuario.setSexo(sexo.trim());
        }
        usuarioRepository.save(usuario);

        if (usuario.getRol() == Rol.PRACTICANTE && horasContrato != null) {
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
            verificarYLimpiarValidaciones(usuario);
        }

        auditoriaService.registrar(dniSolicitante, "ACTUALIZACION USUARIO", "Actualizó datos de " + dniObjetivo);
        return ResponseEntity.ok("Datos del usuario actualizados correctamente.");
    }

    // ========== ELIMINAR USUARIO (admin) ==========
    @DeleteMapping("/admin/eliminar-usuario/{dni}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> eliminarUsuario(@PathVariable String dni) {
        List<Usuario> usuarios = usuarioRepository.findByDni(dni);
        if (usuarios.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Usuario no encontrado."));
        }

        for (Usuario u : usuarios) {
            if (u.getRol() == Rol.PRACTICANTE) {
                long certificados = certificadosEmitidosRepository.countByPracticanteDni(u.getDni());
                if (certificados > 0) {
                    return ResponseEntity.badRequest().body(Map.of("mensaje",
                            "El practicante tiene certificados emitidos. No se puede eliminar para preservar los PDF firmados."));
                }
            }
        }

        try {
            Usuario adminSesion = resolverUsuarioSesion();
            String dniAdmin = adminSesion != null ? adminSesion.getDni() : "DESCONOCIDO";
            auditoriaService.registrar(
                    dniAdmin,
                    "INTENTO ELIMINACION USUARIO (deshabilitado)",
                    "Se solicitó eliminar a: " + dni + " — operación bloqueada por política institucional"
            );
            return ResponseEntity.ok(Map.of("mensaje", "Solicitud procesada: la eliminación de usuarios está deshabilitada por política institucional. El usuario no fue borrado."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("mensaje", "Error al eliminar el usuario."));
        }
    }

    // Endpoint para obtener datos de usuario (con opción de filtrar por rol)
    @GetMapping("/usuario/datos/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH')")
    public ResponseEntity<?> obtenerDatosUsuario(@PathVariable String dni, @RequestParam(required = false) String rol) {
        if (rol != null && !rol.isEmpty()) {
            Usuario user = usuarioRepository.findByDniAndRol(dni, Rol.valueOf(rol)).orElse(null);
            if (user == null) return ResponseEntity.notFound().build();
            Map<String, Object> resp = new HashMap<>();
            resp.put("id", user.getId());
            resp.put("dni", user.getDni());
            resp.put("nombre", user.getNombre());
            resp.put("apellido", user.getApellido());
            resp.put("correo", user.getCorreo());
            resp.put("rol", user.getRol().name());
            resp.put("areaId", user.getArea() != null ? user.getArea().getId() : null);
            resp.put("carrera", user.getCarrera());
            resp.put("universidad", user.getUniversidad());
            resp.put("fechaNacimiento", user.getFechaNacimiento() != null ? user.getFechaNacimiento().toString() : "");
            resp.put("sexo", user.getSexo());
            if (user.getRol() == Rol.PRACTICANTE) {
                HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
                resp.put("horasContrato", horario != null ? horario.getHorasContrato() : 360);
            }
            return ResponseEntity.ok(resp);
        } else {
            List<Usuario> usuarios = usuarioRepository.findByDni(dni);
            if (usuarios.isEmpty()) return ResponseEntity.notFound().build();
            List<Map<String, Object>> lista = new ArrayList<>();
            for (Usuario user : usuarios) {
                Map<String, Object> resp = new HashMap<>();
                resp.put("id", user.getId());
                resp.put("dni", user.getDni());
                resp.put("nombre", user.getNombre());
                resp.put("apellido", user.getApellido());
                resp.put("correo", user.getCorreo());
                resp.put("rol", user.getRol().name());
                resp.put("areaId", user.getArea() != null ? user.getArea().getId() : null);
                resp.put("carrera", user.getCarrera());
                resp.put("universidad", user.getUniversidad());
                resp.put("fechaNacimiento", user.getFechaNacimiento() != null ? user.getFechaNacimiento().toString() : "");
                resp.put("sexo", user.getSexo());
                if (user.getRol() == Rol.PRACTICANTE) {
                    HorarioUsuario horario = horarioUsuarioRepository.findByUsuario(user).orElse(null);
                    resp.put("horasContrato", horario != null ? horario.getHorasContrato() : 360);
                }
                lista.add(resp);
            }
            return ResponseEntity.ok(lista);
        }
    }

    @GetMapping("/mi-progreso")
    public ResponseEntity<Map<String, Object>> miProgreso() {
        Usuario user = resolverUsuarioSesion();
        if (user == null || user.getRol() != Rol.PRACTICANTE) {
            return ResponseEntity.badRequest().build();
        }

        AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(user);
        double horasTotal = progreso.getHorasTotal();
        double horasAcumuladas = progreso.getHorasAcumuladas();

        Map<String, Object> resp = new HashMap<>();
        resp.put("horasTotal", horasTotal);
        resp.put("horasTrabajadas", Math.round(horasAcumuladas * 10.0) / 10.0);
        resp.put("horasRestantes", Math.max(0, Math.round((horasTotal - horasAcumuladas) * 10.0) / 10.0));
        resp.put("certificadoAprobado", user.isCertificadoAprobado());

        String personalidad = user.getPersonalidad();
        int porcentaje = (int) progreso.getPorcentaje();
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

    // ========== PROGRESO DE PRACTICANTES PARA RRHH ==========
    @GetMapping("/rrhh/progreso-practicantes")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<List<Map<String, Object>>> progresoPracticantes() {
        List<Usuario> practicantes = usuarioRepository.findByRol(Rol.PRACTICANTE);
        List<Map<String, Object>> lista = new ArrayList<>();

        for (Usuario p : practicantes) {
            AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(p);
            double horasTotal = progreso.getHorasTotal();
            double horasAcumuladas = progreso.getHorasAcumuladas();
            long diasAsistidos = registroRepo.countDiasAsistidos(p.getDni());

            double porcentaje = progreso.getPorcentaje();

            Map<String, Object> datos = new HashMap<>();
            datos.put("dni", p.getDni());
            datos.put("nombreCompleto", p.getNombre() + " " + p.getApellido());
            datos.put("area", p.getArea() != null ? p.getArea().getNombre() : "Sin área");
            datos.put("horasTotal", horasTotal);
            datos.put("horasAcumuladas", horasAcumuladas);
            datos.put("diasAsistidos", diasAsistidos);
            datos.put("porcentaje", porcentaje);
            datos.put("finalizado", porcentaje >= 100.0);
            datos.put("validadoOperador", p.isValidadoOperador() && porcentaje >= 100);
            datos.put("validadoJefe", p.isValidadoJefe() && porcentaje >= 100);

            boolean puedeDescargar = false;
            if (porcentaje >= 100.0) {
                Optional<RegistroAsistencia> ultimo = registroRepo.findFirstByUsuarioOrderByFechaHoraDesc(p);
                if (ultimo.isPresent()) {
                    LocalDate fechaUltimo = ultimo.get().getFechaHora().toLocalDate();
                    long dias = ChronoUnit.DAYS.between(fechaUltimo, LocalDate.now());
                    if (dias >= 5) puedeDescargar = true;
                }
            }
            datos.put("puedeDescargar", puedeDescargar);

            CertificadosEmitidos ultimaEmision = certificadosEmitidosRepository
                    .findTopByPracticanteDniOrderByFechaEmisionDesc(p.getDni()).orElse(null);
            datos.put("emisionId", ultimaEmision != null ? ultimaEmision.getId() : null);

            String estadoFirma = null;
            if (porcentaje >= 100.0 && p.isValidadoOperador() && p.isValidadoJefe() && ultimaEmision != null) {
                String estadoActual = ultimaEmision.getEstadoFirma();
                if ("PENDIENTE_FIRMA".equals(estadoActual)) {
                    String nombrePdfTemp = "temp_" + p.getDni() + "_" + ultimaEmision.getId() + ".pdf";
                    java.io.File archivoTemp = new java.io.File(pdfDir, "temp_certificados" + java.io.File.separator + nombrePdfTemp);
                    if (!archivoTemp.exists()) {
                        estadoFirma = null;
                        datos.put("emisionId", null);
                    } else {
                        estadoFirma = estadoActual;
                    }
                } else {
                    estadoFirma = estadoActual;
                }
            }
            datos.put("estadoFirma", estadoFirma);
            datos.put("correoEnviado", ultimaEmision != null ? ultimaEmision.getCorreoEnviado() : null);

            lista.add(datos);
        }
        return ResponseEntity.ok(lista);
    }

    // ========== CERTIFICADO EN PDF PARA RRHH (descarga simple) ==========
    @GetMapping("/rrhh/certificado/{dni}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<byte[]> descargarCertificado(@PathVariable String dni) {
        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null) return ResponseEntity.badRequest().build();

        AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(p);
        double horasTotal = progreso.getHorasTotal();
        if (!progreso.isCompleto()) return ResponseEntity.badRequest().body("El practicante no ha completado sus horas.".getBytes());

        Optional<RegistroAsistencia> ultimo = registroRepo.findFirstByUsuarioOrderByFechaHoraDesc(p);
        if (ultimo.isPresent()) {
            long dias = ChronoUnit.DAYS.between(ultimo.get().getFechaHora().toLocalDate(), LocalDate.now());
            if (dias < 5) return ResponseEntity.badRequest().body("No han pasado 5 días hábiles desde la finalización.".getBytes());
        }

        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(bos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);
            document.add(new Paragraph("CERTIFICADO DE PRÁCTICAS").setBold().setFontSize(18));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("El presente certificado acredita que:"));
            document.add(new Paragraph(p.getNombre() + " " + p.getApellido()));
            document.add(new Paragraph("Con DNI: " + p.getDni()));
            document.add(new Paragraph("Ha completado satisfactoriamente " + horasTotal + " horas de prácticas en la Municipalidad Distrital de La Victoria."));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Fecha de emisión: " + LocalDate.now().toString()));
            document.close();
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=certificado_" + p.getDni() + ".pdf")
                    .body(bos.toByteArray());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // ========== HORARIO SEMANAL (FLEXIBLE) ==========
    @PostMapping("/horario-semanal")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR')")
    @Transactional
    public ResponseEntity<String> guardarHorarioSemanal(@RequestBody Map<String, Object> body) {
        try {
            String dni = (String) body.get("dni");
            List<Map<String, Object>> horarios = (List<Map<String, Object>>) body.get("horarios");

            Usuario practicante = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
            if (practicante == null) {
                return ResponseEntity.badRequest().body("El DNI no pertenece a un practicante.");
            }

            String rolSolicitante = SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                    .stream().findFirst().get().getAuthority();
            Usuario solicitanteSesion = resolverUsuarioSesion();
            if (solicitanteSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
            String dniOperador = solicitanteSesion.getDni();

            if (rolSolicitante.contains("OPERADOR")) {
                LocalDate hoy = LocalDate.now();
                List<AuditoriaLog> cambiosHoy = auditoriaService.obtenerLogsDelDia(hoy)
                        .stream()
                        .filter(log -> "HORARIO SEMANAL".equals(log.getAccion())
                                && log.getUsuarioDni().equals(dniOperador)
                                && log.getDetalle() != null && log.getDetalle().contains(dni))
                        .collect(Collectors.toList());
                if (!cambiosHoy.isEmpty()) {
                    return ResponseEntity.badRequest().body("Solo se puede actualizar el horario de un practicante 1 vez por día.");
                }
            }

            List<HorarioSemanal> existentes = horarioSemanalRepository.findByUsuarioId(practicante.getId());
            if (!existentes.isEmpty()) {
                horarioSemanalRepository.deleteAll(existentes);
                entityManager.flush();
                entityManager.clear();
            }

            int sumaHorasSemanales = 0;
            for (Map<String, Object> diaData : horarios) {
                String dia = (String) diaData.get("dia");
                boolean asiste = (Boolean) diaData.get("asiste");

                HorarioSemanal hs = new HorarioSemanal();
                hs.setUsuario(practicante);
                hs.setDia(dia);
                hs.setAsiste(asiste);

                if (asiste) {
                    String horaEntradaStr = (String) diaData.get("horaEntrada");
                    String horaSalidaStr = (String) diaData.get("horaSalida");
                    LocalTime entrada = LocalTime.parse(horaEntradaStr);
                    LocalTime salida = LocalTime.parse(horaSalidaStr);

                    if (entrada.isBefore(LocalTime.of(8, 0)))
                        return ResponseEntity.badRequest().body("La hora de entrada no puede ser menor a las 08:00 AM.");
                    if (salida.isAfter(LocalTime.of(14, 0)))
                        return ResponseEntity.badRequest().body("La hora de salida no puede ser mayor a las 14:00 PM.");
                    if (salida.isBefore(entrada) || salida.equals(entrada))
                        return ResponseEntity.badRequest().body("La hora de salida debe ser posterior a la de entrada.");

                    long minutos = Duration.between(entrada, salida).toMinutes();
                    int horasDia = (int) (minutos / 60);
                    if (horasDia > 6)
                        return ResponseEntity.badRequest().body("La jornada diaria no puede superar las 6 horas.");

                    hs.setHoraEntrada(entrada);
                    hs.setHoraSalida(salida);
                    hs.setHorasMaximas(horasDia);
                    sumaHorasSemanales += horasDia;
                } else {
                    hs.setHoraEntrada(null);
                    hs.setHoraSalida(null);
                    hs.setHorasMaximas(0);
                }
                horarioSemanalRepository.save(hs);
            }

            if (sumaHorasSemanales > 30) {
                List<HorarioSemanal> recienGuardados = horarioSemanalRepository.findByUsuarioId(practicante.getId());
                if (!recienGuardados.isEmpty()) {
                    horarioSemanalRepository.deleteAll(recienGuardados);
                    entityManager.flush();
                    entityManager.clear();
                }
                return ResponseEntity.badRequest().body("La suma semanal no puede superar las 30 horas. Total: " + sumaHorasSemanales);
            }

            auditoriaService.registrar(dniOperador, "HORARIO SEMANAL",
                    "Horario semanal actualizado para practicante " + dni +
                            (rolSolicitante.contains("OPERADOR") ? "" : " (sin restricciones de frecuencia)"));

            return ResponseEntity.ok("Horario semanal guardado correctamente. Total: " + sumaHorasSemanales + " h. Cada cambio queda registrado en auditoría.");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error interno: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    @GetMapping("/horario-semanal/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN','RRHH','OPERADOR')")
    public ResponseEntity<List<Map<String, Object>>> obtenerHorarioSemanal(@PathVariable String dni) {
        Usuario practicante = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (practicante == null) {
            return ResponseEntity.badRequest().build();
        }

        List<HorarioSemanal> horarios = horarioSemanalRepository.findByUsuarioId(practicante.getId());
        List<Map<String, Object>> result = new ArrayList<>();

        String[] diasSemana = {"LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES"};
        Map<String, HorarioSemanal> mapa = new HashMap<>();
        for (HorarioSemanal hs : horarios) {
            mapa.put(hs.getDia(), hs);
        }

        for (String dia : diasSemana) {
            HorarioSemanal hs = mapa.get(dia);
            Map<String, Object> item = new HashMap<>();
            item.put("dia", dia);
            if (hs != null) {
                item.put("asiste", hs.isAsiste());
                if (hs.isAsiste() && hs.getHoraEntrada() != null) {
                    item.put("horaEntrada", hs.getHoraEntrada().toString());
                    item.put("horaSalida", hs.getHoraSalida().toString());
                    item.put("horasMaximas", hs.getHorasMaximas());
                } else {
                    item.put("horaEntrada", null);
                    item.put("horaSalida", null);
                    item.put("horasMaximas", 0);
                }
            } else {
                item.put("asiste", false);
                item.put("horaEntrada", null);
                item.put("horaSalida", null);
                item.put("horasMaximas", 0);
            }
            result.add(item);
        }

        return ResponseEntity.ok(result);
    }

    // ========== ENDPOINTS PARA JEFE DE OFICINA ==========
    @GetMapping("/jefe/practicantes-area")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<List<Map<String, Object>>> practicantesArea() {
        Usuario jefe = resolverUsuarioSesion();
        if (jefe == null) return ResponseEntity.badRequest().build();
        if (jefe.getArea() == null) return ResponseEntity.badRequest().build();

        List<Usuario> practicantes = usuarioRepository.findByRol(Rol.PRACTICANTE);
        List<Map<String, Object>> lista = new ArrayList<>();

        for (Usuario p : practicantes) {
            if (p.getArea() == null || !p.getArea().equals(jefe.getArea())) continue;

            AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(p);
            double horasAcum = progreso.getHorasAcumuladas();
            double porcentaje = progreso.getPorcentaje();

            Map<String, Object> datos = new HashMap<>();
            datos.put("apellidos", p.getApellido());
            datos.put("nombres", p.getNombre());
            datos.put("dni", p.getDni());
            datos.put("area", p.getArea().getNombre());
            datos.put("horasCumplidas", horasAcum);
            datos.put("porcentaje", porcentaje);
            datos.put("certificadoAprobado", p.isCertificadoAprobado() && porcentaje >= 100);

            lista.add(datos);
        }
        return ResponseEntity.ok(lista);
    }

    @PostMapping("/jefe/aprobar-certificacion/{dni}")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<String> aprobarCertificacion(@PathVariable String dni) {
        Usuario jefe = resolverUsuarioSesion();
        if (jefe == null) return ResponseEntity.badRequest().body("Jefe no encontrado.");
        if (jefe.getArea() == null) return ResponseEntity.badRequest().body("Jefe no encontrado.");

        Usuario practicante = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (practicante == null)
            return ResponseEntity.badRequest().body("Practicante no encontrado.");

        if (!jefe.getArea().equals(practicante.getArea()))
            return ResponseEntity.badRequest().body("El practicante no pertenece a su área.");

        if (!asistenciaService.horasCompletas(practicante))
            return ResponseEntity.badRequest().body("El practicante aún no ha completado sus horas.");

        practicante.setValidadoJefe(true);
        practicante.setCertificadoAprobado(true);
        practicante.setFechaCertificacion(LocalDate.now());
        usuarioRepository.save(practicante);

        auditoriaService.registrar(jefe.getDni(), "APROBAR CERTIFICACION",
                "Aprobó certificación de " + dni);

        return ResponseEntity.ok("Certificación aprobada correctamente.");
    }

    // ========== GUARDAR INFORME DEL JEFE ==========
    @PutMapping("/jefe/guardar-informe-jefe/{dni}")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<String> guardarInformeJefe(@PathVariable String dni, @RequestBody Map<String, String> body) {
        Usuario usuarioSesion = resolverUsuarioSesion();
        if (usuarioSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniJefe = usuarioSesion.getDni();
        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null) return ResponseEntity.badRequest().body("Practicante no encontrado.");

        String informe = body.get("informeJefe");
        if (informe == null || informe.trim().isEmpty())
            return ResponseEntity.badRequest().body("Debe proporcionar un número de informe.");

        p.setInformeJefe(informe.trim());
        usuarioRepository.save(p);
        auditoriaService.registrar(dniJefe, "INFORME JEFE", "Informe del jefe para " + dni + ": " + informe);
        return ResponseEntity.ok("Informe del jefe guardado correctamente.");
    }

    // ========== VALIDACIÓN OPERADOR ==========
    @PostMapping("/operador/validar-practicas/{dni}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> validarOperador(@PathVariable String dni) {
        Usuario usuarioSesion = resolverUsuarioSesion();
        if (usuarioSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniOperador = usuarioSesion.getDni();
        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null)
            return ResponseEntity.badRequest().body("Practicante no encontrado.");

        if (!asistenciaService.horasCompletas(p))
            return ResponseEntity.badRequest().body("El practicante aún no completa sus horas.");

        p.setValidadoOperador(true);
        usuarioRepository.save(p);
        auditoriaService.registrar(dniOperador, "VALIDACION OPERADOR", "Validó prácticas de " + dni);
        return ResponseEntity.ok("Validación registrada.");
    }

    // ========== GUARDAR INFORME DEL OPERADOR ==========
    @PutMapping("/operador/guardar-informe-operador/{dni}")
    @PreAuthorize("hasRole('OPERADOR')")
    public ResponseEntity<String> guardarInformeOperador(@PathVariable String dni, @RequestBody Map<String, String> body) {
        Usuario usuarioSesion = resolverUsuarioSesion();
        if (usuarioSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniOperador = usuarioSesion.getDni();
        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null) return ResponseEntity.badRequest().body("Practicante no encontrado.");

        String informe = body.get("informeOperador");
        if (informe == null || informe.trim().isEmpty())
            return ResponseEntity.badRequest().body("Debe proporcionar un número de informe.");

        p.setInformeOperador(informe.trim());
        usuarioRepository.save(p);
        auditoriaService.registrar(dniOperador, "INFORME OPERADOR", "Informe del operador para " + dni + ": " + informe);
        return ResponseEntity.ok("Informe del operador guardado correctamente.");
    }

    // ========== VALIDACIÓN RRHH ==========
    @PostMapping("/rrhh/validar-certificacion/{dni}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<String> validarRRHH(@PathVariable String dni) {
        Usuario usuarioSesion = resolverUsuarioSesion();
        if (usuarioSesion == null) return ResponseEntity.badRequest().body("Usuario no encontrado.");
        String dniRRHH = usuarioSesion.getDni();
        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null)
            return ResponseEntity.badRequest().body("Practicante no encontrado.");

        if (!p.isValidadoJefe() || !p.isValidadoOperador()) {
            return ResponseEntity.badRequest().body("Faltan validaciones previas (Jefe de Oficina y Operador).");
        }

        if (!asistenciaService.horasCompletas(p))
            return ResponseEntity.badRequest().body("El practicante aún no completa sus horas.");

        p.setCertificadoAprobado(true);
        p.setFechaCertificacion(LocalDate.now());
        usuarioRepository.save(p);

        auditoriaService.registrar(dniRRHH, "VALIDACION RRHH", "Validó certificación de " + dni);
        return ResponseEntity.ok("Certificación validada. Ahora puede generar el certificado.");
    }

    // ========== EMISIÓN Y ENVÍO DE CERTIFICADO (PRE-FIRMA) ==========
    @PostMapping("/rrhh/emitir-certificado/{dni}")
    @PreAuthorize("hasRole('RRHH')")
    @Transactional
    public ResponseEntity<?> emitirCertificado(@PathVariable String dni, HttpServletRequest request) {
        Usuario rrhhUser = resolverUsuarioSesion();
        if (rrhhUser == null) return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje", "RRHH no encontrado."));
        String dniRRHH = rrhhUser.getDni();

        Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
        if (p == null) return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje", "Practicante no encontrado."));

        AsistenciaService.ProgresoPracticante progreso = asistenciaService.calcularProgreso(p);
        double horasAcum = progreso.getHorasAcumuladas();

        if (!p.isValidadoJefe() || !p.isValidadoOperador()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje", "Faltan validaciones previas (Jefe de Oficina y Operador)."));
        }
        if (!progreso.isCompleto()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje", "El practicante aún no completa sus horas."));
        }

        CertificadosEmitidos ultimaEmision = certificadosEmitidosRepository
                .findTopByPracticanteDniOrderByFechaEmisionDesc(dni).orElse(null);
        if (ultimaEmision != null && "FIRMADO".equals(ultimaEmision.getEstadoFirma())) {
            boolean informesCambiaron =
                    !java.util.Objects.equals(ultimaEmision.getNumeroInforme(), p.getInformeOperador())
                            || !java.util.Objects.equals(ultimaEmision.getNumeroInformeSecundario(), p.getInformeJefe());
            if (!informesCambiaron) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje",
                        "Este practicante ya cuenta con un certificado firmado. Solo se puede emitir uno nuevo si cambian los números de informe de operador y/o jefe (nueva validación), o si sus horas/porcentaje ya no llegan al 100%."));
            }
        }

        long countEmisiones = certificadosEmitidosRepository.countByPracticanteDni(dni);
        if (countEmisiones >= 50) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "mensaje", "Se ha alcanzado el límite máximo de 50 emisiones para este practicante."));
        }

        LocalDateTime fechaInicio = registroRepo.findPrimeraAsistencia(dni).orElse(null);
        LocalDateTime fechaFin = registroRepo.findUltimaAsistencia(dni).orElse(null);

        int anioActual = LocalDate.now().getYear();
        int siguienteNumero = certificadosEmitidosRepository.getMaxNumeroByAnio(anioActual) + 1;
        String numeroCertificado = anioActual + "-" + String.format("%04d", siguienteNumero);

        String numeroInforme = p.getInformeOperador() != null ? p.getInformeOperador()
                : "INF-" + anioActual + "-" + String.format("%04d", siguienteNumero);
        String numeroInformeSecundario = p.getInformeJefe() != null ? p.getInformeJefe()
                : "INF-" + anioActual + "-" + String.format("%04d", siguienteNumero);

        if (!p.isCertificadoAprobado()) {
            p.setCertificadoAprobado(true);
            p.setFechaCertificacion(LocalDate.now());
            usuarioRepository.save(p);
        }

        byte[] pdfBytes;
        try {
            pdfBytes = certificadoService.generarCertificadoPDF(
                    p, rrhhUser, numeroCertificado, numeroInforme, numeroInformeSecundario,
                    fechaInicio, fechaFin, horasAcum
            );
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "mensaje", "Error al generar el PDF del certificado: " + e.getMessage()));
        }

        java.io.File carpetaTemp = new java.io.File(pdfDir, "temp_certificados");
        if (!carpetaTemp.exists()) carpetaTemp.mkdirs();

        CertificadosEmitidos emision = new CertificadosEmitidos();
        emision.setAnio(anioActual);
        emision.setNumero(siguienteNumero);
        emision.setFechaEmision(LocalDate.now());
        emision.setPracticante(p);
        emision.setRrhh(rrhhUser);
        emision.setNumeroCertificado(numeroCertificado);
        emision.setNumeroInforme(numeroInforme);
        emision.setNumeroInformeSecundario(numeroInformeSecundario);
        emision.setEstadoFirma("PENDIENTE_FIRMA");
        certificadosEmitidosRepository.save(emision);

        String nombrePdf = "temp_" + dni + "_" + emision.getId() + ".pdf";
        java.io.File archivoTemp = new java.io.File(carpetaTemp, nombrePdf);
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(archivoTemp)) {
            fos.write(pdfBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "mensaje", "Error al guardar PDF temporal: " + e.getMessage()));
        }
        auditoriaService.registrar(dniRRHH, "EMITIR CERTIFICADO",
                "Pendiente de firma: " + numeroCertificado + " para " + dni);

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("success", true);
        respuesta.put("numeroCertificado", numeroCertificado);
        respuesta.put("nombrePdf", nombrePdf);
        respuesta.put("urlPdfTemporal", "/api/firmaperu/descargar-temp/" + emision.getId());
        respuesta.put("emisionId", emision.getId());
        respuesta.put("mensaje", "PDF generado. Proceda con la firma digital.");
        return ResponseEntity.ok(respuesta);
    }

    // ========== CONTAR EMISIONES DE UN PRACTICANTE ==========
    @PostMapping("/rrhh/reenviar-correo/{dni}")
    @PreAuthorize("hasRole('RRHH')")
    public ResponseEntity<Map<String, Object>> reenviarCorreo(@PathVariable String dni, @RequestBody Map<String, Long> body) {
        Long emisionId = body.get("emisionId");
        CertificadosEmitidos emision = certificadosEmitidosRepository.findById(emisionId).orElse(null);
        if (emision == null || emision.getRutaPdfFirmado() == null) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "No se encontró el PDF firmado."));
        }
        try {
            java.io.File archivo = new java.io.File(pdfFirmadosDir, emision.getRutaPdfFirmado());
            byte[] pdfFirmadoBytes = java.nio.file.Files.readAllBytes(archivo.toPath());
            Usuario p = usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).orElse(null);
            if (p == null) return ResponseEntity.badRequest().body(Map.of("mensaje", "Practicante no encontrado."));

            String nombreAdjunto = "Certificado_" + emision.getNumeroCertificado().replace("-", "_") + "_FIRMADO.pdf";
            String cuerpo = "Estimado/a " + p.getNombre() + ",\n\n"
                    + "Adjuntamos su certificado de prácticas firmado digitalmente.\n\n"
                    + "Número de certificado: " + emision.getNumeroCertificado() + "\n"
                    + "Fecha de emisión: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "\n\n"
                    + "Atentamente,\nUnidad de Recursos Humanos";

            boolean enviado = emailService.enviarCorreoConAdjunto(
                    p.getCorreo(),
                    "Certificado de Prácticas - Municipalidad Distrital de La Victoria",
                    cuerpo,
                    pdfFirmadoBytes,
                    nombreAdjunto,
                    "munilavictoriachiclayo@zohomail.com",
                    "Unidad de Recursos Humanos"
            );
            emision.setCorreoEnviado(enviado);
            certificadosEmitidosRepository.save(emision);

            if (enviado) {
                return ResponseEntity.ok(Map.of("mensaje", "Correo enviado exitosamente."));
            } else {
                return ResponseEntity.internalServerError().body(Map.of("mensaje", "El servicio de correo no pudo enviar el mensaje. Intente nuevamente."));
            }
        } catch (Exception e) {
            e.printStackTrace();
            emision.setCorreoEnviado(false);
            certificadosEmitidosRepository.save(emision);
            return ResponseEntity.internalServerError().body(Map.of("mensaje", "Error al enviar el correo: " + e.getMessage()));
        }
    }

    // ========== MÉTODO AUXILIAR ==========
    private Usuario resolverUsuarioSesion() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        try {
            Long id = Long.parseLong(auth.getName());
            return usuarioRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void verificarYLimpiarValidaciones(Usuario practicante) {
        if (!asistenciaService.horasCompletas(practicante)) {
            practicante.setValidadoOperador(false);
            practicante.setValidadoJefe(false);
            practicante.setCertificadoAprobado(false);
            practicante.setFechaCertificacion(null);
            usuarioRepository.save(practicante);
        }
    }
}