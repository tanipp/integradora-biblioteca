package com.biblioteca.bot;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

/**
 * Lógica de los comandos: recibe el texto del usuario y devuelve el texto de respuesta.
 * No sabe nada de Telegram, por eso también funciona en el modo consola.
 */
public class LogicaBot {

    static final String MSG_SIN_API =
            "⚠️ No pude comunicarme con la API de la biblioteca. Puede estar apagada o iniciando; "
                    + "intenta de nuevo en un minuto.";

    private static final String AYUDA = """
            Bienvenido a la biblioteca. Comandos disponibles:

            listar -> lista todos los libros
            buscar <id> -> muestra un libro (ejemplo: buscar 1)
            autores -> autores con sus libros
            agregar Título | Sección | autorId | año -> crea un libro
              (el año es opcional; ejemplo: agregar Rayuela | General | 1 | 1963)""";

    private final ClienteApi api;
    private final ObjectMapper mapper = new ObjectMapper();

    public LogicaBot(ClienteApi api) {
        this.api = api;
    }

    public String responder(String texto) {
        if (texto == null || texto.isBlank()) {
            return AYUDA;
        }
        String[] partes = texto.trim().split("\\s+", 2);
        String comando = normalizarComando(partes[0]);
        String argumentos = partes.length > 1 ? partes[1].trim() : "";

        try {
            return switch (comando) {
                case "start", "ayuda", "help" -> AYUDA;
                case "listar" -> listar();
                case "buscar" -> buscar(argumentos);
                case "autores" -> autores();
                case "agregar" -> agregar(argumentos);
                default -> "No entendí ese comando.\n\n" + AYUDA;
            };
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return MSG_SIN_API;
        } catch (JsonProcessingException e) {
            return "La API respondió con un formato inesperado.";
        } catch (IOException e) {
            return MSG_SIN_API;
        }
    }

    // ---------------- comandos ----------------

    private String listar() throws IOException, InterruptedException {
        ClienteApi.Respuesta r = api.get("/libros");
        if (r.status() != 200) {
            return errorGenerico(r);
        }
        JsonNode libros = mapper.readTree(r.cuerpo());
        if (libros.isEmpty()) {
            return "Aún no hay libros registrados.";
        }
        StringBuilder sb = new StringBuilder("Libros disponibles:\n");
        for (JsonNode libro : libros) {
            sb.append("\n").append(formatoLibro(libro));
        }
        return sb.toString();
    }

    private String buscar(String argumento) throws IOException, InterruptedException {
        if (!argumento.matches("\\d+")) {
            return "Indica el id del libro como número. Ejemplo: buscar 1";
        }
        ClienteApi.Respuesta r = api.get("/libros/" + argumento);
        if (r.status() == 404) {
            return "No existe ningún libro con id " + argumento + ".";
        }
        if (r.status() != 200) {
            return errorGenerico(r);
        }
        return formatoLibro(mapper.readTree(r.cuerpo()));
    }

    private String autores() throws IOException, InterruptedException {
        ClienteApi.Respuesta r = api.get("/autores");
        if (r.status() != 200) {
            return errorGenerico(r);
        }
        JsonNode autores = mapper.readTree(r.cuerpo());
        if (autores.isEmpty()) {
            return "Aún no hay autores registrados.";
        }
        StringBuilder sb = new StringBuilder("Autores y sus libros:\n");
        for (JsonNode autor : autores) {
            sb.append("\nAutor #").append(autor.path("id").asLong())
                    .append(": ").append(autor.path("nombre").asText());
            if (autor.hasNonNull("nacionalidad")) {
                sb.append(" (").append(autor.get("nacionalidad").asText()).append(")");
            }
            JsonNode libros = autor.path("libros");
            if (libros.isEmpty()) {
                sb.append("\n   (sin libros)");
            }
            for (JsonNode libro : libros) {
                sb.append("\n   - #").append(libro.path("id").asLong())
                        .append(" ").append(libro.path("titulo").asText())
                        .append(" [").append(libro.path("seccion").asText()).append("]");
            }
        }
        return sb.toString();
    }

    private String agregar(String argumentos) throws IOException, InterruptedException {
        String uso = "Uso: agregar Título | Sección | autorId | año (el año es opcional)\n"
                + "Ejemplo: agregar Rayuela | General | 1 | 1963\n"
                + "Con el comando autores puedes ver los ids de los autores.";
        String[] campos = argumentos.split("\\|");
        if (argumentos.isBlank() || campos.length < 3) {
            return uso;
        }
        String titulo = campos[0].trim();
        String seccion = campos[1].trim();
        String autorId = campos[2].trim();
        String anio = campos.length > 3 ? campos[3].trim() : "";

        if (titulo.isEmpty() || seccion.isEmpty() || !autorId.matches("\\d+")) {
            return "Faltan datos o el autorId no es un número.\n\n" + uso;
        }
        if (!anio.isEmpty() && !anio.matches("\\d{1,4}")) {
            return "El año debe ser un número de hasta 4 dígitos.\n\n" + uso;
        }

        ObjectNode cuerpo = mapper.createObjectNode();
        cuerpo.put("titulo", titulo);
        cuerpo.put("seccion", seccion);
        cuerpo.put("autorId", Long.parseLong(autorId));
        if (!anio.isEmpty()) {
            cuerpo.put("anio", Integer.parseInt(anio));
        }

        ClienteApi.Respuesta r = api.post("/libros", mapper.writeValueAsString(cuerpo));
        return switch (r.status()) {
            case 201 -> "✅ Libro creado:\n" + formatoLibro(mapper.readTree(r.cuerpo()));
            case 401 -> "La API rechazó las credenciales del bot. Revisa usuario y password en credenciales.txt.";
            case 400 -> "La API no aceptó los datos: " + mensajeDeError(r.cuerpo());
            default -> errorGenerico(r);
        };
    }

    // ---------------- utilidades ----------------

    private String formatoLibro(JsonNode libro) {
        StringBuilder sb = new StringBuilder();
        sb.append("#").append(libro.path("id").asLong())
                .append(" ").append(libro.path("titulo").asText());
        if (libro.hasNonNull("anio")) {
            sb.append(" (").append(libro.get("anio").asInt()).append(")");
        }
        sb.append("\n   Sección: ").append(libro.path("seccion").asText());
        sb.append("\n   Autor: ").append(libro.path("autorNombre").asText());
        sb.append("\n   Multa por día: ");
        if (libro.hasNonNull("multaPorDia")) {
            sb.append("$").append(libro.get("multaPorDia").asInt());
        } else {
            sb.append("no disponible por ahora");
        }
        return sb.toString();
    }

    private String mensajeDeError(String cuerpo) {
        try {
            JsonNode json = mapper.readTree(cuerpo);
            StringBuilder sb = new StringBuilder(json.path("error").asText("datos inválidos"));
            for (JsonNode detalle : json.path("detalles")) {
                sb.append("\n- ").append(detalle.asText());
            }
            return sb.toString();
        } catch (IOException e) {
            return "datos inválidos";
        }
    }

    private String errorGenerico(ClienteApi.Respuesta r) {
        return "La API respondió con un error (código " + r.status() + "). Intenta más tarde.";
    }

    /** Acepta "/listar", "listar" y "/listar@MiBot". */
    private String normalizarComando(String palabra) {
        String comando = palabra.toLowerCase();
        if (comando.startsWith("/")) {
            comando = comando.substring(1);
        }
        int arroba = comando.indexOf('@');
        return arroba >= 0 ? comando.substring(0, arroba) : comando;
    }
}
