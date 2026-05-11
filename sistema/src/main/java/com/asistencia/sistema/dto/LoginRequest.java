package com.asistencia.sistema.dto;

public class LoginRequest {
    private String dni;
    private String password;

    // Getters y Setters (Java los necesita para acceder a los campos)
    public String getDni() {
        return dni;
    }
    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }
}