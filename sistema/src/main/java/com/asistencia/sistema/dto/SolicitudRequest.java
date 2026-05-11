package com.asistencia.sistema.dto;

import java.time.LocalDate;

public class SolicitudRequest {
    private String dniPracticante;   // ← DNI del practicante al que se le crea la solicitud
    private String tipo;             // CORRECCION, FALTA, TARDANZA, JUSTIFICACION
    private String motivo;
    private LocalDate fechaSolicitada;

    public String getDniPracticante() { return dniPracticante; }
    public void setDniPracticante(String dniPracticante) { this.dniPracticante = dniPracticante; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public LocalDate getFechaSolicitada() { return fechaSolicitada; }
    public void setFechaSolicitada(LocalDate fechaSolicitada) { this.fechaSolicitada = fechaSolicitada; }
}