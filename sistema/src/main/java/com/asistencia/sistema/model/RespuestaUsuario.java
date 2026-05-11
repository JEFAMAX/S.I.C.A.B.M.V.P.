package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "respuestas_usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "pregunta_id", nullable = false)
    private Pregunta pregunta;

    @Column(nullable = false)
    private LocalDate fechaRespuesta;

    @Column(length = 500)
    private String valor;   // respuesta del usuario
}