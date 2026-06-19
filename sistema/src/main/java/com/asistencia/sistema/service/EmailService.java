package com.asistencia.sistema.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void enviarCorreo(String destinatario, String asunto, String mensaje) {
        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom("munilavictoriachiclayo@zohomail.com"); // ← Debe coincidir con spring.mail.username
            email.setTo(destinatario);
            email.setSubject(asunto);
            email.setText(mensaje);
            mailSender.send(email);
            System.out.println("✅ CORREO ENVIADO EXITOSAMENTE a: " + destinatario);
        } catch (Exception e) {
            System.err.println("❌ ERROR AL ENVIAR CORREO a " + destinatario + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}