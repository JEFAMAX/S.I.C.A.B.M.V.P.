package com.asistencia.sistema.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria_logs")
public class AuditoriaLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_dni")
    private String usuarioDni;   // DNI del usuario que realizó la acción

    @Column(nullable = false)
    private String accion;       // LOGIN, LOGOUT, CAMBIO PASSWORD, SOLICITUD APROBADA, etc.

    private String detalle;      // Texto extra (ej. "Solicitud #3 aprobada")

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(name = "ip_origen")
    private String ipOrigen;

    public AuditoriaLog() {}

    public AuditoriaLog(String usuarioDni, String accion, String detalle, String ipOrigen) {
        this.usuarioDni = usuarioDni;
        this.accion = accion;
        this.detalle = detalle;
        this.fechaHora = LocalDateTime.now();
        this.ipOrigen = ipOrigen;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsuarioDni() { return usuarioDni; }
    public void setUsuarioDni(String usuarioDni) { this.usuarioDni = usuarioDni; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
    public String getIpOrigen() { return ipOrigen; }
    public void setIpOrigen(String ipOrigen) { this.ipOrigen = ipOrigen; }
}