package com.asistencia.sistema.dto;

import java.util.Map;

public class DatosIA {
    private String dni;
    private int edad;
    private String signoZodiacal;
    private String personalidad;
    private long totalAsistencias;
    private long totalTardanzas;
    private long totalFaltas;
    private long totalJustificados;
    private double promedioHorasTrabajadas;
    private Map<String, Integer> ultimaEncuesta;

    // Constructor completo + getters (o usa Lombok @Data si prefieres)
    public DatosIA(String dni, int edad, String signo, String personalidad,
                   long asistencias, long tardanzas, long faltas, long justificados,
                   double promedioHoras, Map<String, Integer> encuesta) {
        this.dni = dni;
        this.edad = edad;
        this.signoZodiacal = signo;
        this.personalidad = personalidad;
        this.totalAsistencias = asistencias;
        this.totalTardanzas = tardanzas;
        this.totalFaltas = faltas;
        this.totalJustificados = justificados;
        this.promedioHorasTrabajadas = promedioHoras;
        this.ultimaEncuesta = encuesta;
    }

    // Getters (puedes generarlos con el IDE)
    public String getDni() { return dni; }
    public int getEdad() { return edad; }
    public String getSignoZodiacal() { return signoZodiacal; }
    public String getPersonalidad() { return personalidad; }
    public long getTotalAsistencias() { return totalAsistencias; }
    public long getTotalTardanzas() { return totalTardanzas; }
    public long getTotalFaltas() { return totalFaltas; }
    public long getTotalJustificados() { return totalJustificados; }
    public double getPromedioHorasTrabajadas() { return promedioHorasTrabajadas; }
    public Map<String, Integer> getUltimaEncuesta() { return ultimaEncuesta; }
}