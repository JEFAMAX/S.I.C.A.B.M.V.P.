package com.asistencia.sistema.service;

import com.asistencia.sistema.model.Usuario;

public class LoginResult {

    private final boolean success;
    private final String errorMessage;   // solo tiene valor si success=false
    private final Usuario usuario;       // solo tiene valor si success=true

    // Constructor PRIVADO, obliga a usar los métodos estáticos
    private LoginResult(boolean success, String errorMessage, Usuario usuario) {
        this.success = success;
        this.errorMessage = errorMessage;
        this.usuario = usuario;
    }

    // Métodos de fábrica (estáticos) para crear resultados comunes
    public static LoginResult success(Usuario usuario) {
        return new LoginResult(true, null, usuario);
    }

    public static LoginResult blocked() {
        return new LoginResult(false, "Usuario bloqueado", null);
    }

    public static LoginResult invalidCredentials() {
        return new LoginResult(false, "Credenciales incorrectas", null);
    }

    public static LoginResult userNotFound() {
        return new LoginResult(false, "Usuario no existe", null);
    }

    // Getters (públicos pero solo lectura)
    public boolean isSuccess() { return success; }
    public String getErrorMessage() { return errorMessage; }
    public Usuario getUsuario() { return usuario; }
}