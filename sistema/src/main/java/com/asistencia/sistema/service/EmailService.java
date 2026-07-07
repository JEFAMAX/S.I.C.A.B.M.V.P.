package com.asistencia.sistema.service;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    /**
     * Envía un correo simple (texto plano) usando la cuenta por defecto.
     * @return true si el envío se completó sin excepciones, false si falló.
     */
    public boolean enviarCorreo(String destinatario, String asunto, String mensaje) {
        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom("munilavictoriachiclayo@zohomail.com"); // ← Debe coincidir con spring.mail.username
            email.setTo(destinatario);
            email.setSubject(asunto);
            email.setText(mensaje);
            mailSender.send(email);
            System.out.println("✅ CORREO ENVIADO EXITOSAMENTE a: " + destinatario);
            return true;
        } catch (Exception e) {
            System.err.println("❌ ERROR AL ENVIAR CORREO a " + destinatario + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Envía un correo con un archivo PDF adjunto, usando un remitente personalizado.
     * @return true si el envío se completó sin excepciones, false si falló.
     */
    public boolean enviarCorreoConAdjunto(String destinatario, String asunto, String mensaje,
                                          byte[] adjunto, String nombreAdjunto,
                                          String fromEmail, String fromName) {
        try {
            MimeMessagePreparator preparator = mimeMessage -> {
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setFrom(new InternetAddress(fromEmail, fromName));
                helper.setTo(destinatario);
                helper.setSubject(asunto);
                helper.setText(mensaje, false); // false = texto plano, si quieres HTML cambia a true
                helper.addAttachment(nombreAdjunto, new ByteArrayDataSource(adjunto, "application/pdf"));
            };
            mailSender.send(preparator);
            System.out.println("✅ CORREO CON CERTIFICADO ENVIADO a: " + destinatario);
            return true;
        } catch (Exception e) {
            System.err.println("❌ ERROR AL ENVIAR CORREO CON CERTIFICADO a " + destinatario + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}