package com.biblioteca.bot;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/** Cliente HTTP del servicio principal. El bot solo le habla a este servicio. */
public class ClienteApi {

    /** Código HTTP y cuerpo de una respuesta. */
    public record Respuesta(int status, String cuerpo) {
    }

    private final HttpClient http;
    private final String baseUrl;
    private final String cabeceraAuth;

    public ClienteApi(String baseUrl, String usuario, String password) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        String credenciales = usuario + ":" + password;
        this.cabeceraAuth = "Basic " + Base64.getEncoder()
                .encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
    }

    /** GET público (no necesita credenciales). */
    public Respuesta get(String ruta) throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(baseUrl + ruta))
                .timeout(Duration.ofSeconds(60)) // margen por si el servicio gratuito está "despertando"
                .header("Accept", "application/json")
                .GET()
                .build();
        return enviar(peticion);
    }

    /** POST protegido: agrega el Basic Auth. */
    public Respuesta post(String ruta, String json) throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(baseUrl + ruta))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Authorization", cabeceraAuth)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        return enviar(peticion);
    }

    private Respuesta enviar(HttpRequest peticion) throws IOException, InterruptedException {
        HttpResponse<String> respuesta = http.send(peticion,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Respuesta(respuesta.statusCode(), respuesta.body());
    }
}
