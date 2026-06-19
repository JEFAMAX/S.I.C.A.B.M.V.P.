package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "horario_semanal")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class HorarioSemanal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String dia; // LUNES, MARTES, ..., VIERNES

    private boolean asiste; // true = SI, false = NO

    private LocalTime horaEntrada; // HH:MM
    private LocalTime horaSalida;  // HH:MM
    private int horasMaximas;      // Calculado automáticamente
}