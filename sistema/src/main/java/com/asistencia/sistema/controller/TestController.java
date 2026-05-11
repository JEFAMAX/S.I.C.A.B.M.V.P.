package com.asistencia.sistema.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @GetMapping("/api/admin/test")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminTest() {
        return "Accediste a ruta de ADMIN";
    }

    @GetMapping("/api/rrhh/test")
    @PreAuthorize("hasRole('RRHH')")
    public String rrhhTest() {
        return "Accediste a ruta de RRHH";
    }

    @GetMapping("/api/practicante/test")
    @PreAuthorize("hasRole('PRACTICANTE')")
    public String practicanteTest() {
        return "Accediste a ruta de PRACTICANTE";
    }

    // 🔍 Endpoint temporal de depuración
    @GetMapping("/api/debug/roles")
    public String debugRoles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return "Usuario: " + auth.getName() + " | Roles: " + auth.getAuthorities().toString();
    }
}