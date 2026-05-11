package com.asistencia.sistema.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_recuperacion")
public class SolicitudRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String dni;
    private String contacto;
    private String estado; // PENDIENTE, APROBADA, RECHAZADA
    private LocalDateTime fechaCreacion;

    private String passwordTemporalPlano; // Contraseña temporal en texto plano

    public SolicitudRecuperacion() {
        this.fechaCreacion = LocalDateTime.now();
        this.estado = "PENDIENTE";
    }

    // Getters y Setters completos
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public String getPasswordTemporalPlano() { return passwordTemporalPlano; }
    public void setPasswordTemporalPlano(String passwordTemporalPlano) { this.passwordTemporalPlano = passwordTemporalPlano; }
}