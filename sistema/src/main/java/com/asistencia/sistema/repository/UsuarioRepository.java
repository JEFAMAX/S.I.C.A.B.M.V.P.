package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByDni(String dni);
    List<Usuario> findByRol(Rol rol);  // Para obtener usuarios por rol
}