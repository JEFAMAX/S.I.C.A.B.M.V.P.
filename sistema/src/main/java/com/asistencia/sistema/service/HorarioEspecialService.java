package com.asistencia.sistema.service;

import com.asistencia.sistema.model.HorarioEspecial;
import com.asistencia.sistema.repository.HorarioEspecialRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class HorarioEspecialService {

    @Autowired
    private HorarioEspecialRepository horarioEspecialRepository;

    // Guardar un nuevo horario especial
    public HorarioEspecial guardar(HorarioEspecial horarioEspecial) {
        return horarioEspecialRepository.save(horarioEspecial);
    }

    // Obtener todos los horarios especiales
    public List<HorarioEspecial> listarTodos() {
        return horarioEspecialRepository.findAll();
    }

    // Buscar horario especial por fecha
    public Optional<HorarioEspecial> buscarPorFecha(LocalDate fecha) {
        return horarioEspecialRepository.findByFecha(fecha);
    }

    // Eliminar un horario especial por ID
    public void eliminar(Long id) {
        horarioEspecialRepository.deleteById(id);
    }
}