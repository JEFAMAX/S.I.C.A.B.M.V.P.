package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Rol;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    // Ahora devuelve lista porque puede haber varios roles con el mismo DNI
    List<Usuario> findByDni(String dni);

    // Buscar por DNI y rol específico (único gracias a la nueva restricción compuesta)
    Optional<Usuario> findByDniAndRol(String dni, Rol rol);

    List<Usuario> findByRol(Rol rol);
}