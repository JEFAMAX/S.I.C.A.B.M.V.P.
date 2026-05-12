package com.asistencia.sistema.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    /**
     * Envía un correo electrónico simple.
     * @param destinatario Dirección de correo del destinatario.
     * @param asunto       Asunto del mensaje.
     * @param mensaje      Cuerpo del mensaje.
     */
    public void enviarCorreo(String destinatario, String asunto, String mensaje) {
        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setTo(destinatario);          // Quién lo recibe
            email.setSubject(asunto);           // Título del correo
            email.setText(mensaje);             // Contenido
            mailSender.send(email);             // ¡Lo envía!
        } catch (Exception e) {
            // Si falla, lo mostramos en consola pero no interrumpe el flujo del sistema
            System.err.println("Error al enviar correo a " + destinatario + ": " + e.getMessage());
        }
    }
}