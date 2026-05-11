package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.Solicitud;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {
    List<Solicitud> findByUsuarioOrderByFechaCreacionDesc(Usuario usuario);
    List<Solicitud> findByEstado(String estado);
}