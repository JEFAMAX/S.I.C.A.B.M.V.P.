package com.asistencia.sistema.service;

import com.asistencia.sistema.dto.RegistroRequest;
import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RecuperacionService recuperacionService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    // Guardar un usuario genérico (admin, etc.)
    public Usuario guardar(Usuario usuario) {
        validarPasswordSegura(usuario.getPassword());
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        return usuarioRepository.save(usuario);
    }

    // Registrar practicante público con validaciones extra
    public void registrarPracticante(RegistroRequest request) throws RuntimeException {
        if (!request.isAceptaTerminos()) {
            throw new RuntimeException("Debe aceptar los términos y condiciones.");
        }
        // Validar DNI peruano (8 dígitos) o carnet de extranjería (11 dígitos)
        String dni = request.getDni();
        if (dni == null || (dni.length() != 8 && dni.length() != 11)) {
            throw new RuntimeException("El documento debe tener 8 dígitos (DNI) o 11 dígitos (Carnet de Extranjería).");
        }
        // Verificar si ya existe un practicante con ese DNI
        if (usuarioRepository.findByDniAndRol(dni, Rol.PRACTICANTE).isPresent()) {
            throw new RuntimeException("El DNI ya está registrado como Practicante.");
        }
        validarPasswordSegura(request.getPassword());
        if (!request.getPassword().equals(request.getConfirmarPassword())) {
            throw new RuntimeException("Las contraseñas no coinciden.");
        }
        if (request.getCorreo() == null || !request.getCorreo().contains("@")) {
            throw new RuntimeException("El correo no es válido.");
        }

        Usuario nuevo = new Usuario();
        nuevo.setDni(dni);
        nuevo.setNombre(request.getNombre());
        nuevo.setApellido(request.getApellido());
        nuevo.setCorreo(request.getCorreo());
        nuevo.setPassword(passwordEncoder.encode(request.getPassword()));
        nuevo.setRol(Rol.PRACTICANTE);
        nuevo.setEstado(true);

        usuarioRepository.save(nuevo);
    }

    // Validación de contraseña: al menos 8 caracteres, 1 mayúscula, 1 minúscula, 1 número, 2 caracteres especiales diferentes
    public void validarPasswordSegura(String password) {
        if (password == null || password.length() < 8) {
            throw new RuntimeException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new RuntimeException("La contraseña debe contener al menos una mayúscula.");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new RuntimeException("La contraseña debe contener al menos una minúscula.");
        }
        if (!password.matches(".*\\d.*")) {
            throw new RuntimeException("La contraseña debe contener al menos un número.");
        }
        // Contar caracteres especiales únicos
        Pattern especial = Pattern.compile("[^a-zA-Z0-9]");
        Matcher matcher = especial.matcher(password);
        Set<String> encontrados = new HashSet<>();
        while (matcher.find()) {
            encontrados.add(matcher.group());
        }
        if (encontrados.size() < 2) {
            throw new RuntimeException("La contraseña debe contener al menos 2 caracteres especiales diferentes (ej: !, @, #, $, %, &, *).");
        }
    }

    // Login con soporte para contraseña temporal, normal y múltiples roles por DNI
    public LoginResult login(String dni, String password) {
        List<Usuario> usuarios = usuarioRepository.findByDni(dni);
        if (usuarios.isEmpty()) {
            return LoginResult.userNotFound();
        }

        // Intentar login con cada usuario que coincida en DNI
        for (Usuario user : usuarios) {
            if (user.isBloqueado()) {
                continue; // probar con otro rol
            }

            // 1. Verificar si la contraseña ingresada coincide con la temporal vigente
            if (recuperacionService.validarPasswordTemporal(user, password)) {
                user.setIntentosFallidos(0);
                usuarioRepository.save(user);
                return LoginResult.success(user);
            }

            // 2. Verificar contraseña normal
            if (passwordEncoder.matches(password, user.getPassword())) {
                user.setIntentosFallidos(0);
                usuarioRepository.save(user);
                return LoginResult.success(user);
            }
        }

        // FIX: si ningún usuario coincidió, la contraseña es inválida para TODAS las
        // cuentas con este DNI (ya se probó contra cada una en el bucle de arriba).
        // Antes solo se penalizaba a la primera cuenta no bloqueada (con `break`), lo
        // que podía bloquear una cuenta distinta a la que el usuario realmente intentó
        // (ej. 3 intentos fallidos contra JEFE terminaban bloqueando a ADMIN si compartían
        // DNI y ADMIN era el primero devuelto por MySQL). Ahora se penaliza a cada cuenta
        // no bloqueada por igual.
        for (Usuario user : usuarios) {
            if (!user.isBloqueado()) {
                user.setIntentosFallidos(user.getIntentosFallidos() + 1);
                if (user.getIntentosFallidos() >= 3) {
                    user.setBloqueado(true);
                }
                usuarioRepository.save(user);
            }
        }
        return LoginResult.invalidCredentials();
    }

    // Método auxiliar para obtener usuario por DNI (devuelve el primero si hay varios)
    // Recomendado: usar findByDniAndRol cuando se conozca el rol esperado
    public Usuario obtenerPorDni(String dni) {
        List<Usuario> usuarios = usuarioRepository.findByDni(dni);
        return usuarios.isEmpty() ? null : usuarios.get(0);
    }

    // Actualizar contraseña (para cambio obligatorio)
    public void actualizarPassword(Usuario usuario, String nuevaPassword) {
        // Encriptar la nueva contraseña y guardarla como principal
        usuario.setPassword(passwordEncoder.encode(nuevaPassword));
        // Limpiar los campos temporales
        usuario.setPasswordTemporal(null);
        usuario.setExpiracionTemporal(null);
        usuario.setCambioPasswordRequerido(false);
        usuarioRepository.save(usuario);
    }
}