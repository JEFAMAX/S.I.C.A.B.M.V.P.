package com.asistencia.sistema.service;

import com.eatthepath.otp.TimeBasedOneTimePasswordGenerator;
import org.apache.commons.codec.binary.Base32;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.Key;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class TotpService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    // La clave de encriptación debe ser una cadena Base64 de 32 bytes (256 bits)
    // Genera una con: openssl rand -base64 32
    @Value("${totp.encryption.key}")
    private String encryptionKeyBase64;

    private final TimeBasedOneTimePasswordGenerator totp = new TimeBasedOneTimePasswordGenerator();

    /**
     * Genera una nueva clave secreta en formato Base32 (compatible con Google Authenticator).
     */
    public String generarSecreto() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[20];
        random.nextBytes(bytes);
        Base32 base32 = new Base32();
        return base32.encodeAsString(bytes);
    }

    /**
     * Encripta una clave secreta para almacenarla en la base de datos.
     */
    public String encriptarSecreto(String secretoPlano) {
        try {
            SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(encryptionKeyBase64), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);
            byte[] encrypted = cipher.doFinal(secretoPlano.getBytes());
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + encrypted.length);
            byteBuffer.put(iv);
            byteBuffer.put(encrypted);
            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            throw new RuntimeException("Error al encriptar secreto 2FA", e);
        }
    }

    /**
     * Desencripta una clave secreta almacenada en la base de datos.
     */
    public String desencriptarSecreto(String secretoEncriptado) {
        try {
            byte[] data = Base64.getDecoder().decode(secretoEncriptado);
            ByteBuffer byteBuffer = ByteBuffer.wrap(data);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);
            byte[] encrypted = new byte[byteBuffer.remaining()];
            byteBuffer.get(encrypted);
            SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(encryptionKeyBase64), "AES");
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);
            return new String(cipher.doFinal(encrypted));
        } catch (Exception e) {
            throw new RuntimeException("Error al desencriptar secreto 2FA", e);
        }
    }

    /**
     * Genera el nombre de cuenta para Google Authenticator: "SICAB:usuario@correo"
     */
    public String generarAccountName(String correo) {
        return "SICAB:" + correo;
    }

    /**
     * Verifica un código TOTP contra la clave secreta (en texto plano).
     */
    public boolean verificarCodigo(String secretoPlano, String codigoIngresado) {
        try {
            // Convertir la clave de texto Base32 a un objeto Key
            Base32 base32 = new Base32();
            byte[] decodedKey = base32.decode(secretoPlano);
            Key key = new SecretKeySpec(decodedKey, "HmacSHA1");

            return totp.generateOneTimePasswordString(key, Instant.now()).equals(codigoIngresado);
        } catch (Exception e) {
            return false;
        }
    }
}