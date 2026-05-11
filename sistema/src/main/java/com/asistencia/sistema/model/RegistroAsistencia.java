package com.asistencia.sistema.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "registros_asistencia")
public class RegistroAsistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false)
    private String tipo;   // ENTRADA o SALIDA

    @Column(nullable = false)
    private String estado; // A_TIEMPO, TARDANZA

    // NUEVO CAMPO
    @Column(nullable = false)
    private double horasTrabajadas = 0;

    // Constructores
    public RegistroAsistencia() {}

    public RegistroAsistencia(Usuario usuario, LocalDateTime fechaHora, String tipo, String estado) {
        this.usuario = usuario;
        this.fechaHora = fechaHora;
        this.tipo = tipo;
        this.estado = estado;
    }

    // Getters y Setters (incluye el nuevo)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public double getHorasTrabajadas() { return horasTrabajadas; }
    public void setHorasTrabajadas(double horasTrabajadas) { this.horasTrabajadas = horasTrabajadas; }
}