package com.asistencia.sistema.service;

import com.asistencia.sistema.dto.RegistroRequest;
import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Optional;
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
        if (usuarioRepository.findByDni(dni).isPresent()) {
            throw new RuntimeException("El DNI ya está registrado.");
        }
        validarPasswordSegura(request.getPassword());
        if (!request.getPassword().equals(request.getConfirmarPassword())) {
            throw new RuntimeException("Las contraseñas no coinciden.");
        }
        if (!request.getCorreo().contains("@")) {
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

    // Login con soporte para contraseña temporal y normal
    public LoginResult login(String dni, String password) {
        Optional<Usuario> optionalUser = usuarioRepository.findByDni(dni);
        if (optionalUser.isEmpty()) {
            return LoginResult.userNotFound();
        }

        Usuario user = optionalUser.get();

        if (user.isBloqueado()) {
            return LoginResult.blocked();
        }

        // 1. Verificar si la contraseña ingresada coincide con la temporal vigente
        if (recuperacionService.validarPasswordTemporal(user, password)) {
            user.setIntentosFallidos(0);
            usuarioRepository.save(user);
            return LoginResult.success(user);
        }

        // 2. Verificar contraseña normal
        if (!passwordEncoder.matches(password, user.getPassword())) {
            user.setIntentosFallidos(user.getIntentosFallidos() + 1);
            if (user.getIntentosFallidos() >= 3) {
                user.setBloqueado(true);
            }
            usuarioRepository.save(user);
            return LoginResult.invalidCredentials();
        }

        // Éxito
        user.setIntentosFallidos(0);
        usuarioRepository.save(user);
        return LoginResult.success(user);
    }

    // Método auxiliar para obtener usuario por DNI
    public Usuario obtenerPorDni(String dni) {
        return usuarioRepository.findByDni(dni).orElse(null);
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