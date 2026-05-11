package com.asistencia.sistema.controller;

import com.asistencia.sistema.model.HorarioEspecial;
import com.asistencia.sistema.service.HorarioEspecialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/horarios-especiales")
public class HorarioEspecialController {

    @Autowired
    private HorarioEspecialService horarioEspecialService;

    // Crear un horario especial (solo ADMIN o RRHH)
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    public ResponseEntity<HorarioEspecial> crear(@RequestBody HorarioEspecial horarioEspecial) {
        HorarioEspecial nuevo = horarioEspecialService.guardar(horarioEspecial);
        return ResponseEntity.ok(nuevo);
    }

    // Listar todos los horarios especiales (cualquiera autenticado)
    @GetMapping
    public ResponseEntity<List<HorarioEspecial>> listar() {
        List<HorarioEspecial> lista = horarioEspecialService.listarTodos();
        return ResponseEntity.ok(lista);
    }

    // Buscar por fecha (cualquiera autenticado)
    @GetMapping("/fecha/{fecha}")
    public ResponseEntity<HorarioEspecial> buscarPorFecha(@PathVariable String fecha) {
        LocalDate date = LocalDate.parse(fecha); // formato ISO: "2026-04-30"
        Optional<HorarioEspecial> horario = horarioEspecialService.buscarPorFecha(date);
        return horario.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar un horario especial (solo ADMIN o RRHH)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RRHH')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        horarioEspecialService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}