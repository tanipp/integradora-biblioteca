package com.biblioteca.bot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Conexión con Telegram mediante long polling: pregunta por mensajes nuevos (getUpdates)
 * y contesta cada uno con sendMessage. Corre en tu computadora; no necesita URL pública.
 */
public class ConexionBot {

    private static final int LIMITE_TELEGRAM = 4000; // Telegram acepta hasta 4096 caracteres por mensaje

    private final String urlBase;
    private final LogicaBot logica;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public ConexionBot(String token, LogicaBot logica) {
        this.urlBase = "https://api.telegram.org/bot" + token + "/";
        this.logica = logica;
    }

    public void iniciar() {
        System.out.println("Bot iniciado. Escríbele en Telegram (Ctrl+C para detenerlo).");
        long offset = 0;
        while (true) {
            try {
                JsonNode respuesta = pedirActualizaciones(offset);
                if (!respuesta.path("ok").asBoolean()) {
                    System.err.println("Telegram respondió con error: " + respuesta.path("description").asText()
                            + " (revisa que el token de token.txt sea correcto)");
                    dormir(5000);
                    continue;
                }
                for (JsonNode actualizacion : respuesta.path("result")) {
                    offset = actualizacion.path("update_id").asLong() + 1;
                    procesar(actualizacion);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // Solo se imprime el tipo de error: el mensaje podría contener la URL con el token.
                System.err.println("Problema de conexión con Telegram (" + e.getClass().getSimpleName()
                        + "). Reintentando en 5 segundos...");
                dormir(5000);
            }
        }
    }

    private JsonNode pedirActualizaciones(long offset) throws IOException, InterruptedException {
        HttpRequest peticion = HttpRequest.newBuilder(
                        URI.create(urlBase + "getUpdates?timeout=30&offset=" + offset))
                .timeout(Duration.ofSeconds(45))
                .GET()
                .build();
        HttpResponse<String> respuesta = http.send(peticion,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return mapper.readTree(respuesta.body());
    }

    private void procesar(JsonNode actualizacion) throws IOException, InterruptedException {
        JsonNode mensaje = actualizacion.path("message");
        long chatId = mensaje.path("chat").path("id").asLong();
        String texto = mensaje.path("text").asText(null);
        if (chatId == 0 || texto == null) {
            return; // fotos, stickers, etc.
        }
        String respuesta;
        try {
            respuesta = logica.responder(texto);
        } catch (RuntimeException e) {
            respuesta = "Ocurrió un error inesperado. Intenta de nuevo.";
        }
        enviar(chatId, respuesta);
    }

    private void enviar(long chatId, String texto) throws IOException, InterruptedException {
        for (int inicio = 0; inicio < texto.length(); inicio += LIMITE_TELEGRAM) {
            String trozo = texto.substring(inicio, Math.min(texto.length(), inicio + LIMITE_TELEGRAM));
            ObjectNode cuerpo = mapper.createObjectNode();
            cuerpo.put("chat_id", chatId);
            cuerpo.put("text", trozo);
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlBase + "sendMessage"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(cuerpo),
                            StandardCharsets.UTF_8))
                    .build();
            http.send(peticion, HttpResponse.BodyHandlers.discarding());
        }
    }

    private void dormir(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
