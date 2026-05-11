package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "preguntas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private String categoria;

    @Column(nullable = false)
    private String tipoRespuesta;  // LIKERT, SI_NO, etc.

    @Column(length = 300)
    private String opciones;       // JSON con opciones
}