package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.RespuestaUsuario;
import com.asistencia.sistema.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;

@Repository
public interface RespuestaUsuarioRepository extends JpaRepository<RespuestaUsuario, Long> {

    // Obtener las preguntas respondidas por un usuario desde una fecha
    @Query("SELECT r.pregunta.id FROM RespuestaUsuario r WHERE r.usuario = :usuario AND r.fechaRespuesta >= :desde")
    List<Long> findPreguntaIdsRespondidasDesde(Usuario usuario, java.time.LocalDate desde);
    @Query("SELECT p.categoria, r.valor FROM RespuestaUsuario r JOIN r.pregunta p WHERE r.usuario.id = :usuarioId AND r.fechaRespuesta = (SELECT MAX(r2.fechaRespuesta) FROM RespuestaUsuario r2 WHERE r2.usuario.id = :usuarioId)")
    List<Object[]> findUltimasRespuestasByUsuario(@Param("usuarioId") Long usuarioId);
}