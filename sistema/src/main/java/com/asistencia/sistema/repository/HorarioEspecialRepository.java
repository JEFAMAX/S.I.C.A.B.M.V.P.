package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.HorarioEspecial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface HorarioEspecialRepository extends JpaRepository<HorarioEspecial, Long> {
    // Buscar horario especial por fecha
    Optional<HorarioEspecial> findByFecha(LocalDate fecha);
}