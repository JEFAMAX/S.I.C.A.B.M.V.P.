package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.HorarioSemanal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HorarioSemanalRepository extends JpaRepository<HorarioSemanal, Long> {
    List<HorarioSemanal> findByUsuarioId(Long usuarioId);
}