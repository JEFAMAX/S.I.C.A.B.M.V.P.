package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Feriado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface FeriadoRepository extends JpaRepository<Feriado, Long> {
    Optional<Feriado> findByFecha(LocalDate fecha);
}