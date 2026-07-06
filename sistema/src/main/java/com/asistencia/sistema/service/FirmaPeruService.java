package com.asistencia.sistema.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Base64;

@Service
public class FirmaPeruService {

    @Value("${firmaperu.client-id}")
    private String clientId;

    @Value("${firmaperu.client-secret}")
    private String clientSecret;

    @Value("${firmaperu.token-url}")
    private String tokenUrl;

    @Value("${firmaperu.base-url}")
    private String baseUrl;

    public String obtenerToken() throws Exception {
        String body = "client_id=" + URLEncoder.encode(clientId, "UTF-8") +
                "&client_secret=" + URLEncoder.encode(clientSecret, "UTF-8");

        URL url = new URL(tokenUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = body.getBytes("UTF-8");
            os.write(input, 0, input.length);
        }

        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            response.append(line.trim());
        }
        br.close();

        return response.toString();
    }

    public String generarParamBase64(String nombrePdf, int posX, int posY) throws Exception {
        String token = obtenerToken();

        String json = "{"
                + "\"signatureFormat\":\"PAdES\","
                + "\"signatureLevel\":\"B\","
                + "\"signaturePackaging\":\"enveloped\","
                + "\"certificateFilter\":\".*\","
                + "\"webTsa\":\"\","
                + "\"userTsa\":\"\","
                + "\"passwordTsa\":\"\","
                + "\"theme\":\"claro\","
                + "\"visiblePosition\":true,"
                + "\"contactInfo\":\"\","
                + "\"signatureReason\":\"Soy el autor de este documento\","
                + "\"bachtOperation\":false,"
                + "\"oneByOne\":true,"
                + "\"signatureStyle\":1,"
                + "\"imageToStamp\":\"" + baseUrl + "/img/firma.png\","
                + "\"stampTextSize\":14,"
                + "\"stampWordWrap\":37,"
                + "\"stampPage\":1,"
                + "\"positionx\":" + posX + ","
                + "\"positiony\":" + posY + ","
                + "\"uploadDocumentSigned\":\"" + baseUrl + "/api/firmaperu/upload\","
                + "\"certificationSignature\":false,"
                + "\"token\":\"" + token + "\""
                + "}";

        return Base64.getEncoder().encodeToString(json.getBytes());
    }
}