package com.asistencia.sistema.dto;

public class HorarioRequest {

    private String dni;
    private String horaEntrada;   // Ej: "08:00"
    private String horaSalida;    // Ej: "14:00"
    private int horasMaximas;

    // Getters y Setters completos
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getHoraEntrada() { return horaEntrada; }
    public void setHoraEntrada(String horaEntrada) { this.horaEntrada = horaEntrada; }

    public String getHoraSalida() { return horaSalida; }
    public void setHoraSalida(String horaSalida) { this.horaSalida = horaSalida; }

    public int getHorasMaximas() { return horasMaximas; }
    public void setHorasMaximas(int horasMaximas) { this.horasMaximas = horasMaximas; }
}