package com.asistencia.sistema.repository;

import com.asistencia.sistema.model.CertificadosEmitidos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CertificadosEmitidosRepository extends JpaRepository<CertificadosEmitidos, Long> {
    @Query("SELECT COALESCE(MAX(c.numero), 0) FROM CertificadosEmitidos c WHERE c.anio = :anio")
    int getMaxNumeroByAnio(@Param("anio") int anio);

    long countByPracticanteDni(String dni);

    Optional<CertificadosEmitidos> findTopByPracticanteDniOrderByFechaEmisionDesc(String dni);
}