package com.asistencia.sistema.dto;

public class UsuarioInfo {
    private Long id;
    private String dni;
    private String nombre;
    private String apellido;
    private String rol;
    private boolean cambioRequerido;
    private boolean cumpleaños;
    private String mensajeCumpleaños;

    // Constructor completo
    public UsuarioInfo(Long id, String dni, String nombre, String apellido, String rol,
                       boolean cambioRequerido, boolean cumpleaños, String mensajeCumpleaños) {
        this.id = id;
        this.dni = dni;
        this.nombre = nombre;
        this.apellido = apellido;
        this.rol = rol;
        this.cambioRequerido = cambioRequerido;
        this.cumpleaños = cumpleaños;
        this.mensajeCumpleaños = mensajeCumpleaños;
    }

    // Getters
    public Long getId() { return id; }
    public String getDni() { return dni; }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
    public String getRol() { return rol; }
    public boolean isCambioRequerido() { return cambioRequerido; }
    public boolean isCumpleaños() { return cumpleaños; }
    public String getMensajeCumpleaños() { return mensajeCumpleaños; }
}