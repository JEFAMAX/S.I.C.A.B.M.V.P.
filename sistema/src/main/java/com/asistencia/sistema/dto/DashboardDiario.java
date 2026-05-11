package com.asistencia.sistema.dto;

public class DashboardDiario {
    private String fecha;
    private long totalAsistencias;
    private long totalTardanzas;
    private long totalFaltas;
    private long totalJustificados;

    public DashboardDiario(String fecha, long totalAsistencias, long totalTardanzas, long totalFaltas, long totalJustificados) {
        this.fecha = fecha;
        this.totalAsistencias = totalAsistencias;
        this.totalTardanzas = totalTardanzas;
        this.totalFaltas = totalFaltas;
        this.totalJustificados = totalJustificados;
    }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public long getTotalAsistencias() { return totalAsistencias; }
    public void setTotalAsistencias(long totalAsistencias) { this.totalAsistencias = totalAsistencias; }
    public long getTotalTardanzas() { return totalTardanzas; }
    public void setTotalTardanzas(long totalTardanzas) { this.totalTardanzas = totalTardanzas; }
    public long getTotalFaltas() { return totalFaltas; }
    public void setTotalFaltas(long totalFaltas) { this.totalFaltas = totalFaltas; }
    public long getTotalJustificados() { return totalJustificados; }
    public void setTotalJustificados(long totalJustificados) { this.totalJustificados = totalJustificados; }
}