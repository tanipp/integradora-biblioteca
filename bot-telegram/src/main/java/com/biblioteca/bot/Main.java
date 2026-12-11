package com.biblioteca.bot;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

/**
 * Punto de entrada del bot.
 *   mvn -q compile exec:java                           -> bot de Telegram
 *   mvn -q compile exec:java -Dexec.args="--consola"   -> prueba en la terminal (sin Telegram)
 *
 * Lee token.txt y credenciales.txt de la carpeta desde donde se ejecuta (bot-telegram/).
 */
public class Main {

    private static final String API_URL_POR_DEFECTO = "http://localhost:8080";

    public static void main(String[] args) {
        boolean modoConsola = Arrays.asList(args).contains("--consola");

        Properties credenciales = leerCredenciales();
        String usuario = credenciales.getProperty("usuario", "").trim();
        String password = credenciales.getProperty("password", "").trim();
        String apiUrl = System.getenv("API_URL");
        if (apiUrl == null || apiUrl.isBlank()) {
            apiUrl = credenciales.getProperty("api_url", API_URL_POR_DEFECTO).trim();
        }

        if (usuario.isEmpty() || password.isEmpty()) {
            salir("credenciales.txt debe tener las líneas usuario= y password=");
        }

        ClienteApi api = new ClienteApi(apiUrl, usuario, password);
        LogicaBot logica = new LogicaBot(api);
        System.out.println("API configurada: " + apiUrl);

        if (modoConsola) {
            new ModoConsola(logica).iniciar();
        } else {
            new ConexionBot(leerToken(), logica).iniciar();
        }
    }

    private static String leerToken() {
        try {
            String token = Files.readString(Path.of("token.txt"), StandardCharsets.UTF_8).trim();
            if (token.isEmpty()) {
                salir("token.txt está vacío. Pega el token que te dio BotFather.");
            }
            return token;
        } catch (IOException e) {
            salir("No encontré token.txt. Copia token.txt.example como token.txt y pega tu token.");
            return null; // inalcanzable
        }
    }

    private static Properties leerCredenciales() {
        Properties props = new Properties();
        try (Reader lector = Files.newBufferedReader(Path.of("credenciales.txt"), StandardCharsets.UTF_8)) {
            props.load(lector);
        } catch (IOException e) {
            salir("No encontré credenciales.txt. Copia credenciales.txt.example como credenciales.txt y edítalo.");
        }
        return props;
    }

    private static void salir(String mensaje) {
        System.err.println("ERROR: " + mensaje);
        System.exit(1);
    }
}
