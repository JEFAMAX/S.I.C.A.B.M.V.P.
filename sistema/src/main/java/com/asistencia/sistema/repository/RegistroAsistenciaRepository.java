package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.RegistroAsistencia;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RegistroAsistenciaRepository extends JpaRepository<RegistroAsistencia, Long> {

    @Query("SELECT r FROM RegistroAsistencia r WHERE r.usuario = :usuario AND r.fechaHora >= :inicioDelDia ORDER BY r.fechaHora DESC")
    List<RegistroAsistencia> findUltimoDelDia(@Param("usuario") Usuario usuario, @Param("inicioDelDia") LocalDateTime inicioDelDia);

    List<RegistroAsistencia> findByUsuarioOrderByFechaHoraDesc(Usuario usuario);

    @Query("SELECT r FROM RegistroAsistencia r WHERE r.fechaHora >= :inicio AND r.fechaHora < :fin")
    List<RegistroAsistencia> findByFecha(@Param("inicio") LocalDateTime inicio, @Param("fin") LocalDateTime fin);

    @Query("SELECT r.estado, COUNT(r) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni GROUP BY r.estado")
    List<Object[]> countByUsuarioAndEstado(@Param("dni") String dni);

    @Query("SELECT AVG(r.horasTrabajadas) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni")
    Double avgHorasTrabajadasByUsuario(@Param("dni") String dni);

    // Para el resumen del día
    List<RegistroAsistencia> findByUsuarioAndFechaHoraBetween(Usuario usuario, LocalDateTime inicio, LocalDateTime fin);

    // Días únicos con asistencia (A_TIEMPO o TARDANZA)
    @Query("SELECT COUNT(DISTINCT FUNCTION('DATE', r.fechaHora)) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni AND r.estado IN ('A_TIEMPO', 'TARDANZA')")
    long countDiasAsistidos(@Param("dni") String dni);

    @Query("SELECT COALESCE(SUM(r.horasTrabajadas), 0.0) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni")
    Double sumHorasTrabajadas(@Param("dni") String dni);

    @Query("SELECT MIN(r.fechaHora) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni")
    Optional<LocalDateTime> findPrimeraAsistencia(@Param("dni") String dni);

    @Query("SELECT MAX(r.fechaHora) FROM RegistroAsistencia r WHERE r.usuario.dni = :dni")
    Optional<LocalDateTime> findUltimaAsistencia(@Param("dni") String dni);

    // NUEVO: Obtener el último registro de un usuario
    Optional<RegistroAsistencia> findFirstByUsuarioOrderByFechaHoraDesc(Usuario usuario);
}