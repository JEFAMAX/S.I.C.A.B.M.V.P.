package com.asistencia.sistema.service;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.Period;

@Service
public class CumpleañosService {

    public String generarMensaje(String nombre, LocalDate fechaNacimiento, String personalidad) {
        if (fechaNacimiento == null) return null;

        LocalDate hoy = LocalDate.now();
        MonthDay hoyMesDia = MonthDay.from(hoy);
        MonthDay nacMesDia = MonthDay.from(fechaNacimiento);

        if (!hoyMesDia.equals(nacMesDia)) {
            return null; // no es su cumpleaños
        }

        int edad = Period.between(fechaNacimiento, hoy).getYears();
        String signo = obtenerSignoZodiacal(fechaNacimiento);

        String extra = "";
        if (personalidad != null) {
            switch (personalidad) {
                case "Reflexivo":
                    extra = "Eres una persona profunda y analítica. ¡Sigue iluminando con tu sabiduría!";
                    break;
                case "Equilibrado":
                    extra = "Tienes un balance admirable. ¡Que la armonía te acompañe siempre!";
                    break;
                case "Enérgico":
                    extra = "Tu energía es contagiosa. ¡Nunca dejes de brillar!";
                    break;
            }
        }

        return String.format(
                "¡Feliz cumpleaños, %s! Hoy cumples %d años. Eres del signo %s. %s ¡Que tengas un día espectacular!",
                nombre, edad, signo, extra
        );
    }

    private String obtenerSignoZodiacal(LocalDate fecha) {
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