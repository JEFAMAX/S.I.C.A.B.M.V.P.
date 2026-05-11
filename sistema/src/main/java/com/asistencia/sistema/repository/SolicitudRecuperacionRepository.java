package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.SolicitudRecuperacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SolicitudRecuperacionRepository extends JpaRepository<SolicitudRecuperacion, Long> {

    List<SolicitudRecuperacion> findByEstado(String estado);

    // Límite de 5 minutos entre solicitudes del mismo DNI
    Optional<SolicitudRecuperacion> findTopByDniAndFechaCreacionAfterOrderByFechaCreacionDesc(String dni, LocalDateTime fecha);

    // Última solicitud de un DNI (para notificación)
    Optional<SolicitudRecuperacion> findTopByDniOrderByFechaCreacionDesc(String dni);
}