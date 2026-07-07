package com.asistencia.sistema.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

@Service
public class FirmaPeruTokenService {

    @Value("${firmaperu.client-id}")
    private String clientId;

    @Value("${firmaperu.client-secret}")
    private String clientSecret;

    @Value("${firmaperu.token-url}")
    private String tokenUrl;

    private String cachedToken;
    private Instant tokenExpiry = Instant.MIN;

    public synchronized String obtenerToken() throws Exception {
        if (cachedToken != null && Instant.now().isBefore(tokenExpiry.minusSeconds(300))) {
            return cachedToken;
        }

        String body = "client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8) +
                "&client_secret=" + URLEncoder.encode(clientSecret, StandardCharsets.UTF_8);

        URL url = new URL(tokenUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = body.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int status = conn.getResponseCode();
        if (status < 200 || status >= 300) {
            String errorBody;
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.InputStreamReader(conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream(),
                            StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line.trim());
                errorBody = sb.toString();
            } catch (Exception ignored) {
                errorBody = "(sin cuerpo de respuesta legible)";
            }
            throw new RuntimeException("FirmaPerú devolvió HTTP " + status + " al solicitar el token: " + errorBody);
        }

        StringBuilder response = new StringBuilder();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line.trim());
            }
        }

        String jwt = response.toString();
        // Decodificar payload para extraer exp
        String[] parts = jwt.split("\\.");
        if (parts.length == 3) {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode payload = new ObjectMapper().readTree(decoded);
            if (payload.has("exp")) {
                long expSeconds = payload.get("exp").asLong();
                tokenExpiry = Instant.ofEpochSecond(expSeconds);
            }
        }

        cachedToken = jwt;
        return jwt;
    }
}