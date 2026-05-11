package com.asistencia.sistema.service;

import com.asistencia.sistema.dto.DatosIA;
import com.asistencia.sistema.model.Usuario;
import com.asistencia.sistema.repository.RegistroAsistenciaRepository;
import com.asistencia.sistema.repository.RespuestaUsuarioRepository;
import com.asistencia.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Service
public class DatosIAService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RegistroAsistenciaRepository registroRepo;

    @Autowired
    private RespuestaUsuarioRepository respuestaRepo;

    public List<DatosIA> generarDatosEntrenamiento() {
        List<Usuario> usuarios = usuarioRepository.findAll();
        List<DatosIA> resultado = new ArrayList<>();

        for (Usuario u : usuarios) {
            // Edad y signo
            int edad = 0;
            String signo = "";
            if (u.getFechaNacimiento() != null) {
                edad = Period.between(u.getFechaNacimiento(), LocalDate.now()).getYears();
                signo = obtenerSigno(u.getFechaNacimiento());
            }

            // Totales de asistencia
            long asistencias = 0, tardanzas = 0, faltas = 0, justificados = 0;

            try {
                List<Object[]> stats = registroRepo.countByUsuarioAndEstado(u.getDni());
                if (stats != null) {
                    for (Object[] row : stats) {
                        String estado = (String) row[0];
                        long count = ((Number) row[1]).longValue();
                        switch (estado) {
                            case "ASISTIO": asistencias = count; break;
                            case "TARDANZA": tardanzas = count; break;
                            case "FALTA": faltas = count; break;
                            case "JUSTIFICADO": justificados = count; break;
                        }
                    }
                }
            } catch (Exception e) {
                // si no hay registros, se queda en 0
            }

            // Promedio horas trabajadas
            double promedioHoras = 0.0;
            try {
                Double avgHoras = registroRepo.avgHorasTrabajadasByUsuario(u.getDni());
                if (avgHoras != null) {
                    promedioHoras = avgHoras;
                }
            } catch (Exception e) {
                // se queda en 0.0
            }

            // Última encuesta
            Map<String, Integer> encuesta = new HashMap<>();
            try {
                List<Object[]> ultimasRespuestas = respuestaRepo.findUltimasRespuestasByUsuario(u.getId());
                if (ultimasRespuestas != null) {
                    for (Object[] row : ultimasRespuestas) {
                        String categoria = (String) row[0];
                        Integer valor = ((Number) row[1]).intValue();
                        encuesta.put(categoria, valor);
                    }
                }
            } catch (Exception e) {
                // encuesta vacía
            }

            DatosIA dto = new DatosIA(
                    u.getDni(), edad, signo, u.getPersonalidad(),
                    asistencias, tardanzas, faltas, justificados,
                    promedioHoras, encuesta
            );
            resultado.add(dto);
        }
        return resultado;
    }

    private String obtenerSigno(LocalDate fecha) {
        int dia = fecha.getDayOfMonth();
        int mes = fecha.getMonthValue();
        if ((mes == 3 && dia >= 21) || (mes == 4 && dia <= 19)) return "Aries";
        if ((mes == 4 && dia >= 20) || (mes == 5 && dia <= 20)) return "Tauro";
        if ((mes == 5 && dia >= 21) || (mes == 6 && dia <= 20)) return "Géminis";
        if ((mes == 6 && dia >= 21) || (mes == 7 && dia <= 22)) return "Cáncer";
        if ((mes == 7 && dia >= 23) || (mes == 8 && dia <= 22)) return "Leo";
        if ((mes == 8 && dia >= 23) || (mes == 9 && dia <= 22)) return "Virgo";
        if ((mes == 9 && dia >= 23) || (mes == 10 && dia <= 22)) return "Libra";
        if ((mes == 10 && dia >= 23) || (mes == 11 && dia <= 21)) return "Escorpio";
        if ((mes == 11 && dia >= 22) || (mes == 12 && dia <= 21)) return "Sagitario";
        if ((mes == 12 && dia >= 22) || (mes == 1 && dia <= 19)) return "Capricornio";
        if ((mes == 1 && dia >= 20) || (mes == 2 && dia <= 18)) return "Acuario";
        return "Piscis";
    }
}