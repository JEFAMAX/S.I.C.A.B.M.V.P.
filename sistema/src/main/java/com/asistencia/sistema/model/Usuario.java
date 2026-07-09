package com.asistencia.sistema.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate fechaUltimoCambioArea;

    @ManyToOne
    @JoinColumn(name = "area_id")
    private Area area;

    @Column(unique = true, nullable = false)
    private String dni;

    private String correo;
    private String password;

    private String nombre;
    private String apellido;
    private LocalDate fechaNacimiento;
    private LocalDate fechaUltimaEncuesta;

    // NUEVOS CAMPOS PARA CERTIFICACIÓN
    private String carrera;
    private String universidad;
    private String sexo; // 'M' o 'F'

    @Enumerated(EnumType.STRING)
    private Rol rol;

    private boolean estado = true;
    private int intentosFallidos = 0;
    private boolean bloqueado = false;

    // Recuperación de contraseña
    private String passwordTemporal;
    private LocalDateTime expiracionTemporal;
    private boolean cambioPasswordRequerido = false;

    // Encuesta de personalidad
    private String personalidad;

    //Autenticador 2FA
    @Column(name = "secreto_2fa")
    private String secreto2fa;

    @Column(name = "usando_2fa")
    private Boolean usando2fa = false;

    // Certificación de prácticas
    private boolean certificadoAprobado = false;
    private LocalDate fechaCertificacion;

    // Validaciones operador y jefe
    private boolean validadoOperador = false;
    private boolean validadoJefe = false;

    // NUEVOS CAMPOS PARA INFORMES DE VALIDACIÓN
    private String informeOperador;   // INF-2026-0003 (operador)
    private String informeJefe;       // INF-2026-0005 (jefe de oficina)
}