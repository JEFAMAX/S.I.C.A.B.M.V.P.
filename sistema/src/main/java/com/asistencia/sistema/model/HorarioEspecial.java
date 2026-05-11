package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "horarios_especiales")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class HorarioEspecial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;          // Ej: 2026-04-30

    @Column(nullable = false)
    private String descripcion;       // Ej: "Cierre institucional por víspera de feriado"

    private LocalTime horaEntrada;    // Puede ser null si no es laborable
    private LocalTime horaSalida;

    @Column(nullable = false)
    private boolean laborable = true; // false = día no laborable (feriado total)
}