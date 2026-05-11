package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.HorarioUsuario;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HorarioUsuarioRepository extends JpaRepository<HorarioUsuario, Long> {
    Optional<HorarioUsuario> findByUsuario(Usuario usuario);
}