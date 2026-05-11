package com.asistencia.sistema.dto;

public class LoginResponse {
    private String status;
    private String message;
    private UsuarioInfo usuario;
    private boolean cambioRequerido;

    // Constructor para éxito con usuario e indicador de cambio
    public LoginResponse(String status, String message, UsuarioInfo usuario, boolean cambioRequerido) {
        this.status = status;
        this.message = message;
        this.usuario = usuario;
        this.cambioRequerido = cambioRequerido;
    }

    // Constructor para éxito sin indicador de cambio (por defecto false)
    public LoginResponse(String status, String message, UsuarioInfo usuario) {
        this(status, message, usuario, false);
    }

    // Constructor para errores (sin usuario, cambioRequerido false)
    public LoginResponse(String status, String message) {
        this(status, message, null, false);
    }

    // Getters
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public UsuarioInfo getUsuario() { return usuario; }
    public boolean isCambioRequerido() { return cambioRequerido; }
}