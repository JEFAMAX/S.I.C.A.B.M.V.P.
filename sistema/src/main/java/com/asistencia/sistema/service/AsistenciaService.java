package com.asistencia.sistema.service;

import com.asistencia.sistema.model.*;
import com.asistencia.sistema.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AsistenciaService {

    @Autowired private RegistroAsistenciaRepository registroRepo;
    @Autowired private FeriadoRepository feriadoRepository;
    @Autowired private HorarioUsuarioRepository horarioRepo;
    @Autowired private HorarioEspecialRepository horarioEspecialRepository;
    @Autowired private SolicitudService solicitudService;

    private static final LocalTime HORA_ENTRADA_DEFAULT = LocalTime.of(8, 0);
    private static final LocalTime HORA_SALIDA_DEFAULT = LocalTime.of(14, 0);
    private static final int TOLERANCIA_ENTRADA_MINUTOS = 15;
    private static final int TOLERANCIA_SALIDA_MINUTOS  = 60;

    public RegistroAsistencia marcar(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();

        // Feriado
        if (feriadoRepository.findByFecha(hoy).isPresent()) {
            throw new RuntimeException("No se puede marcar en un día feriado.");
        }

        // Horario especial
        HorarioEspecial horarioEspecial = horarioEspecialRepository.findByFecha(hoy).orElse(null);
        if (horarioEspecial != null) {
            if (!horarioEspecial.isLaborable()) {
                throw new RuntimeException("Día no laborable (feriado institucional).");
            }
            HorarioUsuario horarioUsuario = horarioRepo.findByUsuario(usuario).orElse(null);
            LocalTime turnoInicio = (horarioUsuario != null) ? horarioUsuario.getHoraEntrada() : HORA_ENTRADA_DEFAULT;
            LocalTime turnoFin    = (horarioUsuario != null) ? horarioUsuario.getHoraSalida() : HORA_SALIDA_DEFAULT;
            LocalTime especialInicio = horarioEspecial.getHoraEntrada();
            LocalTime especialFin    = horarioEspecial.getHoraSalida();
            if (especialInicio != null && especialFin != null) {
                boolean seCruzan = turnoInicio.isBefore(especialFin) && turnoFin.isAfter(especialInicio);
                if (!seCruzan) {
                    Solicitud justificacion = new Solicitud();
                    justificacion.setUsuario(usuario);
                    justificacion.setTipo("JUSTIFICACION");
                    justificacion.setMotivo("Día con horario especial (" + horarioEspecial.getDescripcion() +
                            "). Turno del practicante (" + turnoInicio + " - " + turnoFin +
                            ") no incluido en horario (" + especialInicio + " - " + especialFin + ").");
                    justificacion.setFechaSolicitada(hoy);
                    justificacion.setEstado("APROBADA");
                    solicitudService.guardar(justificacion);
                    throw new RuntimeException("Su turno no está incluido en el horario especial de hoy. " +
                            "Se ha generado una justificación automática.");
                }
            }
        }

        // Registros del día
        LocalDateTime inicioDelDia = hoy.atStartOfDay();
        List<RegistroAsistencia> registrosHoy = registroRepo.findUltimoDelDia(usuario, inicioDelDia);

        // 5 min entre marcaciones
        if (!registrosHoy.isEmpty()) {
            LocalDateTime ultimoRegistro = registrosHoy.get(0).getFechaHora();
            if (Duration.between(ultimoRegistro, ahora).toMinutes() < 5) {
                throw new RuntimeException("Debe esperar 5 minutos entre marcaciones.");
            }
        }

        // Tipo
        boolean hayEntrada = registrosHoy.stream().anyMatch(r -> r.getTipo().equals("ENTRADA"));
        boolean haySalida  = registrosHoy.stream().anyMatch(r -> r.getTipo().equals("SALIDA"));
        String tipo;
        if (!hayEntrada) tipo = "ENTRADA";
        else if (!haySalida) tipo = "SALIDA";
        else throw new RuntimeException("Ya ha completado su jornada el día de hoy.");

        // Horario de referencia
        HorarioUsuario horario = horarioRepo.findByUsuario(usuario).orElse(null);
        LocalTime horaEntradaRef, horaSalidaRef;
        if (horarioEspecial != null && horarioEspecial.getHoraEntrada() != null && horarioEspecial.getHoraSalida() != null) {
            horaEntradaRef = horarioEspecial.getHoraEntrada();
            horaSalidaRef  = horarioEspecial.getHoraSalida();
        } else if (horario != null) {
            horaEntradaRef = horario.getHoraEntrada();
            horaSalidaRef  = horario.getHoraSalida();
        } else {
            horaEntradaRef = HORA_ENTRADA_DEFAULT;
            horaSalidaRef  = HORA_SALIDA_DEFAULT;
        }

        String estado = "A_TIEMPO";
        double horasCalculadas = 0;

        if (tipo.equals("ENTRADA")) {
            if (ahora.toLocalTime().isAfter(horaEntradaRef.plusMinutes(TOLERANCIA_ENTRADA_MINUTOS))) {
                estado = "TARDANZA";
            }
        } else { // SALIDA
            if (ahora.toLocalTime().isAfter(horaSalidaRef.plusMinutes(TOLERANCIA_SALIDA_MINUTOS))) {
                throw new RuntimeException("Fuera de horario para marcar salida. La salida debe ser antes de "
                        + horaSalidaRef.plusMinutes(TOLERANCIA_SALIDA_MINUTOS));
            }
            // Calcular horas
            RegistroAsistencia entradaHoy = registrosHoy.stream()
                    .filter(r -> r.getTipo().equals("ENTRADA"))
                    .findFirst().orElse(null);
            if (entradaHoy != null) {
                LocalDateTime inicioReal = entradaHoy.getFechaHora();
                // Si la entrada fue dentro de la tolerancia, contar desde la hora oficial
                if (!entradaHoy.getEstado().equals("TARDANZA") &&
                        inicioReal.toLocalTime().isBefore(horaEntradaRef.plusMinutes(TOLERANCIA_ENTRADA_MINUTOS))) {
                    inicioReal = LocalDateTime.of(hoy, horaEntradaRef);
                }
                // Si la salida es dentro de la tolerancia, contar hasta la hora oficial de salida
                LocalDateTime finReal = ahora;
                if (ahora.toLocalTime().isBefore(horaSalidaRef.plusMinutes(TOLERANCIA_SALIDA_MINUTOS))
                        && ahora.toLocalTime().isAfter(horaSalidaRef.minusMinutes(1))) {
                    finReal = LocalDateTime.of(hoy, horaSalidaRef);
                }
                long minutos = Duration.between(inicioReal, finReal).toMinutes();
                double horas = minutos / 60.0;
                horasCalculadas = Math.min(horas, horario != null ? horario.getHorasMaximas() : 6);
            }
        }

        RegistroAsistencia registro = new RegistroAsistencia(usuario, ahora, tipo, estado);
        registro.setHorasTrabajadas(horasCalculadas);
        return registroRepo.save(registro);
    }

    public List<RegistroAsistencia> obtenerHistorial(Usuario usuario) {
        return registroRepo.findByUsuarioOrderByFechaHoraDesc(usuario);
    }

    public List<RegistroAsistencia> obtenerRegistrosDelDia(Usuario usuario, LocalDate fecha) {
        LocalDateTime inicio = fecha.atStartOfDay();
        LocalDateTime fin = fecha.plusDays(1).atStartOfDay();
        return registroRepo.findByUsuarioAndFechaHoraBetween(usuario, inicio, fin);
    }
}