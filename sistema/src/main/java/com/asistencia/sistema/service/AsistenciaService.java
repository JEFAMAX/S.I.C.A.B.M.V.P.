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

    @Autowired
    private RegistroAsistenciaRepository registroRepo;

    @Autowired
    private FeriadoRepository feriadoRepository;

    @Autowired
    private HorarioUsuarioRepository horarioRepo;

    @Autowired
    private HorarioEspecialRepository horarioEspecialRepository;

    @Autowired
    private SolicitudService solicitudService;

    private static final LocalTime HORA_ENTRADA_DEFAULT = LocalTime.of(8, 0);
    private static final LocalTime HORA_SALIDA_DEFAULT = LocalTime.of(18, 0);
    private static final int TOLERANCIA_MINUTOS_DEFAULT = 30;

    public RegistroAsistencia marcar(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();

        // 1. Verificar feriado
        if (feriadoRepository.findByFecha(hoy).isPresent()) {
            throw new RuntimeException("No se puede marcar en un día feriado.");
        }

        // 2. Obtener horario especial del día (si existe)
        HorarioEspecial horarioEspecial = horarioEspecialRepository.findByFecha(hoy).orElse(null);

        // 3. Si hay horario especial, evaluar compatibilidad
        if (horarioEspecial != null) {
            if (!horarioEspecial.isLaborable()) {
                throw new RuntimeException("Día no laborable (feriado institucional).");
            }

            HorarioUsuario horarioUsuario = horarioRepo.findByUsuario(usuario).orElse(null);
            LocalTime turnoInicio = (horarioUsuario != null) ? horarioUsuario.getHoraEntrada() : HORA_ENTRADA_DEFAULT;
            LocalTime turnoFin = (horarioUsuario != null) ? horarioUsuario.getHoraSalida() : HORA_SALIDA_DEFAULT;

            LocalTime especialInicio = horarioEspecial.getHoraEntrada();
            LocalTime especialFin = horarioEspecial.getHoraSalida();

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

        // 4. Obtener registros del día
        LocalDateTime inicioDelDia = hoy.atStartOfDay();
        List<RegistroAsistencia> registrosHoy = registroRepo.findUltimoDelDia(usuario, inicioDelDia);

        // 5. Control de 5 minutos entre marcaciones
        if (!registrosHoy.isEmpty()) {
            LocalDateTime ultimoRegistro = registrosHoy.get(0).getFechaHora();
            long minutosDesdeUltimo = Duration.between(ultimoRegistro, ahora).toMinutes();
            if (minutosDesdeUltimo < 5) {
                throw new RuntimeException("Debe esperar 5 minutos entre marcaciones.");
            }
        }

        // 6. Determinar tipo de marcación
        String tipo;
        boolean hayEntrada = registrosHoy.stream().anyMatch(r -> r.getTipo().equals("ENTRADA"));
        boolean haySalida = registrosHoy.stream().anyMatch(r -> r.getTipo().equals("SALIDA"));

        if (!hayEntrada) {
            tipo = "ENTRADA";
        } else if (!haySalida) {
            tipo = "SALIDA";
        } else {
            throw new RuntimeException("Ya ha completado su jornada el día de hoy.");
        }

        // 7. Obtener horario de referencia para evaluar estado
        HorarioUsuario horario = horarioRepo.findByUsuario(usuario).orElse(null);
        LocalTime horaEntradaReferencia;
        LocalTime horaSalidaReferencia;
        int toleranciaMinutos = (horario != null) ? 30 : TOLERANCIA_MINUTOS_DEFAULT;

        if (horarioEspecial != null && horarioEspecial.getHoraEntrada() != null && horarioEspecial.getHoraSalida() != null) {
            horaEntradaReferencia = horarioEspecial.getHoraEntrada();
            horaSalidaReferencia = horarioEspecial.getHoraSalida();
        } else if (horario != null) {
            horaEntradaReferencia = horario.getHoraEntrada();
            horaSalidaReferencia = horario.getHoraSalida();
        } else {
            horaEntradaReferencia = HORA_ENTRADA_DEFAULT;
            horaSalidaReferencia = HORA_SALIDA_DEFAULT;
        }

        // 8. Evaluar estado (solo para ENTRADA)
        String estado = "A_TIEMPO";
        if (tipo.equals("ENTRADA")) {
            if (ahora.toLocalTime().isAfter(horaEntradaReferencia.plusMinutes(toleranciaMinutos))) {
                estado = "TARDANZA";
            }
        }

        // 9. Para SALIDA, verificar que no exceda el límite si hay horario especial
        if (tipo.equals("SALIDA") && horarioEspecial != null && horaSalidaReferencia != null) {
            if (ahora.toLocalTime().isAfter(horaSalidaReferencia)) {
                throw new RuntimeException("Fuera del horario especial. La salida no puede ser después de " + horaSalidaReferencia);
            }
        }

        // 10. Calcular horas trabajadas (solo si es SALIDA)
        double horasCalculadas = 0;
        if (tipo.equals("SALIDA")) {
            RegistroAsistencia entradaHoy = registrosHoy.stream()
                    .filter(r -> r.getTipo().equals("ENTRADA"))
                    .findFirst().orElse(null);
            if (entradaHoy != null) {
                long minutosTrabajados = Duration.between(entradaHoy.getFechaHora(), ahora).toMinutes();
                int horasCompletas = (int) (minutosTrabajados / 60);
                horasCalculadas = horasCompletas;

                if (horario != null && horasCompletas > horario.getHorasMaximas()) {
                    horasCalculadas = horario.getHorasMaximas();
                }
            }
        }

        // 11. Guardar registro
        RegistroAsistencia registro = new RegistroAsistencia(usuario, ahora, tipo, estado);
        registro.setHorasTrabajadas(horasCalculadas);
        return registroRepo.save(registro);
    }

    public List<RegistroAsistencia> obtenerHistorial(Usuario usuario) {
        return registroRepo.findByUsuarioOrderByFechaHoraDesc(usuario);
    }

    // NUEVO: Obtener los registros de un usuario en una fecha específica
    public List<RegistroAsistencia> obtenerRegistrosDelDia(Usuario usuario, LocalDate fecha) {
        LocalDateTime inicio = fecha.atStartOfDay();
        LocalDateTime fin = fecha.plusDays(1).atStartOfDay();
        return registroRepo.findByUsuarioAndFechaHoraBetween(usuario, inicio, fin);
    }
}