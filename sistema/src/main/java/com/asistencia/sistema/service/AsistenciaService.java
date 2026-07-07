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
import java.util.Optional;

@Service
public class AsistenciaService {

    @Autowired private RegistroAsistenciaRepository registroRepo;
    @Autowired private FeriadoRepository feriadoRepository;
    @Autowired private HorarioUsuarioRepository horarioRepo;
    @Autowired private HorarioEspecialRepository horarioEspecialRepository;
    @Autowired private SolicitudService solicitudService;
    @Autowired private HorarioSemanalRepository horarioSemanalRepository;

    private static final LocalTime HORA_ENTRADA_DEFAULT = LocalTime.of(8, 0);
    private static final LocalTime HORA_SALIDA_DEFAULT = LocalTime.of(14, 0);
    private static final int TOLERANCIA_ENTRADA_MINUTOS = 15;
    private static final int TOLERANCIA_SALIDA_MINUTOS  = 60;

    public RegistroAsistencia marcar(Usuario usuario) {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();

        // Bloquear sábados y domingos
        java.time.DayOfWeek diaSemana = ahora.getDayOfWeek();
        if (diaSemana == java.time.DayOfWeek.SATURDAY || diaSemana == java.time.DayOfWeek.SUNDAY) {
            throw new RuntimeException("No se permite marcar asistencia en sábados ni domingos.");
        }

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

        // Horario de referencia (se prioriza horario semanal del día)
        String nombreDia = ahora.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, new java.util.Locale("es", "PE")).toUpperCase();
        List<HorarioSemanal> horariosSemana = horarioSemanalRepository.findByUsuarioId(usuario.getId());
        Optional<HorarioSemanal> horarioHoy = horariosSemana.stream()
                .filter(h -> h.getDia().equals(nombreDia))
                .findFirst();

        LocalTime horaEntradaRef, horaSalidaRef;
        int horasMaximas;

        if (horarioHoy.isPresent()) {
            HorarioSemanal hs = horarioHoy.get();
            if (!hs.isAsiste()) {
                throw new RuntimeException("Hoy no tiene programada asistencia según su horario semanal.");
            }
            horaEntradaRef = hs.getHoraEntrada();
            horaSalidaRef = hs.getHoraSalida();
            horasMaximas = hs.getHorasMaximas();
        } else {
            HorarioUsuario horario = horarioRepo.findByUsuario(usuario).orElse(null);
            if (horario != null) {
                horaEntradaRef = horario.getHoraEntrada();
                horaSalidaRef = horario.getHoraSalida();
                horasMaximas = horario.getHorasMaximas();
            } else {
                horaEntradaRef = HORA_ENTRADA_DEFAULT;
                horaSalidaRef = HORA_SALIDA_DEFAULT;
                horasMaximas = 6;
            }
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
                horasCalculadas = Math.min(horas, horasMaximas);
            }
        }

        RegistroAsistencia registro = new RegistroAsistencia(usuario, ahora, tipo, estado);
        registro.setHorasTrabajadas(horasCalculadas);
        return registroRepo.save(registro);
    }
    /**
     * Calcula el progreso de horas de un practicante contra las horas de SU
     * contrato (HorarioUsuario.horasContrato). Si el practicante no tiene
     * horario asignado, se usa 360 horas como valor por defecto — mismo
     * comportamiento que antes, ahora centralizado en un solo lugar.
     */
    public ProgresoPracticante calcularProgreso(Usuario usuario) {
        HorarioUsuario horario = horarioRepo.findByUsuario(usuario).orElse(null);
        double horasTotal = (horario != null && horario.getHorasContrato() != null)
                ? horario.getHorasContrato() : 360;

        Double horasAcumuladas = registroRepo.sumHorasTrabajadas(usuario.getDni());
        if (horasAcumuladas == null) horasAcumuladas = 0.0;

        double porcentaje = horasTotal > 0
                ? Math.min(100, Math.round((horasAcumuladas / horasTotal) * 100.0))
                : 0;

        boolean completo = horasAcumuladas >= horasTotal;

        return new ProgresoPracticante(horasTotal, horasAcumuladas, porcentaje, completo);
    }

    /** Atajo cuando solo se necesita saber si ya completó el 100%. */
    public boolean horasCompletas(Usuario usuario) {
        return calcularProgreso(usuario).isCompleto();
    }

    /** Resultado inmutable del cálculo de progreso de un practicante. */
    public static class ProgresoPracticante {
        private final double horasTotal;
        private final double horasAcumuladas;
        private final double porcentaje;
        private final boolean completo;

        public ProgresoPracticante(double horasTotal, double horasAcumuladas, double porcentaje, boolean completo) {
            this.horasTotal = horasTotal;
            this.horasAcumuladas = horasAcumuladas;
            this.porcentaje = porcentaje;
            this.completo = completo;
        }

        public double getHorasTotal() { return horasTotal; }
        public double getHorasAcumuladas() { return horasAcumuladas; }
        public double getPorcentaje() { return porcentaje; }
        public boolean isCompleto() { return completo; }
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