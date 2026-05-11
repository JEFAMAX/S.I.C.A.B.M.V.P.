package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.AuditoriaLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditoriaLogRepository extends JpaRepository<AuditoriaLog, Long> {
    List<AuditoriaLog> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime inicio, LocalDateTime fin);
    List<AuditoriaLog> findByUsuarioDniOrderByFechaHoraDesc(String usuarioDni);
}