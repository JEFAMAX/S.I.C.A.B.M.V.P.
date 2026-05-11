package com.asistencia.sistema.model;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "horarios_usuarios")
public class HorarioUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    private LocalTime horaEntrada;
    private LocalTime horaSalida;
    private int horasMaximas;       // horas máximas por día (ej. 6)

    // NUEVO CAMPO
    private Double horasContrato;   // total de horas que debe cumplir en su contrato (ej. 360)

    // Constructores
    public HorarioUsuario() {}

    public HorarioUsuario(Usuario usuario, String horaEntrada, String horaSalida, int horasMaximas) {
        this.usuario = usuario;
        this.horaEntrada = LocalTime.parse(horaEntrada);
        this.horaSalida = LocalTime.parse(horaSalida);
        this.horasMaximas = horasMaximas;
    }

    // Getters y Setters (si no usas Lombok, copia estos)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalTime getHoraEntrada() { return horaEntrada; }
    public void setHoraEntrada(LocalTime horaEntrada) { this.horaEntrada = horaEntrada; }
    public LocalTime getHoraSalida() { return horaSalida; }
    public void setHoraSalida(LocalTime horaSalida) { this.horaSalida = horaSalida; }
    public int getHorasMaximas() { return horasMaximas; }
    public void setHorasMaximas(int horasMaximas) { this.horasMaximas = horasMaximas; }

    public Double getHorasContrato() { return horasContrato; }
    public void setHorasContrato(Double horasContrato) { this.horasContrato = horasContrato; }
}