# Proyecto Integrador: Biblioteca

Aplicación distribuida compuesta por tres servicios que se comunican mediante HTTP:

```
Alumno en Telegram
   -> Bot de Telegram en Java (ejecución local)
      -> Servicio Principal (Spring Boot + MySQL en TiDB Cloud, desplegado en Render)
         -> Servicio Auxiliar de multas (Spring Boot sin base de datos, desplegado en Render)
```

El bot únicamente se comunica con el servicio principal. El servicio principal consulta la multa correspondiente al servicio auxiliar y la incorpora automáticamente en la respuesta de cada libro.

---

## Datos de entrega

| Dato | Valor |
| :--- | :--- |
| **Repositorio GitHub** | `https://github.com/tanipp/integradora-biblioteca` |
| **URL Servicio Principal** | `https://servicio-principal.onrender.com` |
| **URL Servicio Auxiliar** | `https://biblioteca-auxiliar.onrender.com` |
| **Username del Bot** | `@TaniaBallesteros_Integradora` |

---

## Credenciales de prueba (Basic Auth)

| Usuario | Contraseña |
| :--- | :--- |
| `biblioteca` | `Biblioteca2026` |

Se configuran mediante las variables de entorno `APP_USER` y `APP_PASS` en el servicio principal. Protegen exclusivamente las operaciones de escritura (`POST`); todas las consultas (`GET`) son públicas.

---

## Tarifas de multa por sección

| Sección | Multa por día de atraso |
| :--- | :--- |
| Infantil | \$3.00 |
| Juvenil | \$4.00 |
| General | \$5.00 |
| Referencia | \$10.00 |

**Ejemplo:** Un libro de la sección `General` con `4` días de atraso devuelve `multaPorDia: 4` y `multaTotal: 20`.

---

## Estructura del repositorio

```text
servicio-principal/   API REST en Spring Boot + JPA + MySQL (TiDB Cloud) + Basic Auth
servicio-auxiliar/    API REST en Spring Boot para cálculo de multas (sin base de datos)
bot-telegram/         Cliente Bot de Telegram en Java
```

---

## Endpoints de los servicios

### Servicio Principal (`https://servicio-principal.onrender.com`)

| Método | Ruta | Acceso | Respuestas |
| :--- | :--- | :--- | :--- |
| `GET` | `/libros` | Público | `200 OK` (lista de libros con `multaPorDia`) |
| `GET` | `/libros/{id}` | Público | `200 OK`, `404 Not Found` si no existe |
| `GET` | `/autores` | Público | `200 OK` (autores con sus libros) |
| `GET` | `/autores/{id}/libros` | Público | `200 OK`, `404 Not Found` si el autor no existe |
| `POST` | `/libros` | Basic Auth | `201 Created`, `400 Bad Request`, `401 Unauthorized` |
| `POST` | `/autores` | Basic Auth | `201 Created`, `400 Bad Request`, `401 Unauthorized` |
| `GET` | `/salud` | Público | `200 OK` |

**Ejemplo de cuerpo para `POST /libros`:**
```json
{
  "titulo": "El principito",
  "seccion": "Infantil",
  "autorId": 2,
  "anio": 1943
}
```

**Ejemplo de respuesta de libro (con multa integrada desde el servicio auxiliar):**
```json
{
  "id": 1,
  "titulo": "El principito",
  "seccion": "Infantil",
  "anio": 1943,
  "autorId": 2,
  "autorNombre": "Antoine de Saint-Exupéry",
  "multaPorDia": 3
}
```

> **Tolerancia a fallos:** Si el servicio auxiliar no responde o se encuentra suspendido, el servicio principal captura la excepción y entrega el catálogo de libros sin interrumpir el servicio (omitiendo el campo `multaPorDia`).

### Servicio Auxiliar (`https://biblioteca-auxiliar.onrender.com`)

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/multa?seccion=Infantil&diasAtraso=3` | Devuelve `{"seccion":"Infantil","diasAtraso":3,"multaPorDia":3,"multaTotal":9}` |
| `GET` | `/tarifas` | Devuelve la tabla de tarifas configuradas por sección |

---

## Variables de entorno (Despliegue en Render)

### Servicio Principal

| Variable | Descripción |
| :--- | :--- |
| `DB_URL` | Cadena JDBC de MySQL en TiDB Cloud (`jdbc:mysql://gateway01.ap-northeast-1.prod.aws.tidbcloud.com:4000/test?sslMode=VERIFY_IDENTITY`) |
| `DB_USER` | Usuario de conexión a TiDB Cloud |
| `DB_PASS` | Contraseña de conexión a TiDB Cloud |
| `APP_USER` | Usuario único para Basic Auth (`biblioteca`) |
| `APP_PASS` | Contraseña única para Basic Auth (`Biblioteca2026`) |
| `AUXILIAR_URL` | URL pública del servicio auxiliar (`https://biblioteca-auxiliar.onrender.com`) |
| `PORT` | Puerto asignado automáticamente por Render |

### Servicio Auxiliar
- `PORT` (asignado automáticamente por Render).

---

## Ejecución en entorno local

**Requisitos:** Java 17 y Apache Maven.

```bash
# 1. Levantar el servicio auxiliar (puerto 8081)
cd servicio-auxiliar
mvn spring-boot:run

# 2. Levantar el servicio principal (puerto 8080) en otra terminal
cd servicio-principal
export DB_URL="jdbc:mysql://[gateway01.ap-northeast-1.prod.aws.tidbcloud.com:4000/test?sslMode=VERIFY_IDENTITY](https://gateway01.ap-northeast-1.prod.aws.tidbcloud.com:4000/test?sslMode=VERIFY_IDENTITY)"
export DB_USER="tu_usuario_tidb"
export DB_PASS="tu_password_tidb"
export APP_USER="biblioteca"
export APP_PASS="Biblioteca2026"
export AUXILIAR_URL="http://localhost:8081"
mvn spring-boot:run
```

---

## Cómo funciona y cómo correr el Bot de Telegram

### Arquitectura y funcionamiento interno del bot
El bot está desarrollado en Java (usando `TelegramBots` y `java.net.http.HttpClient`) y se divide en cuatro componentes principales:
1. **`Main.java`:** Lee los archivos locales `token.txt` y `credenciales.txt` (que no se suben a GitHub), inicializa la sesión con la API de Telegram mediante *long polling* o arranca `ModoConsola.java` si se ejecuta con `--consola`.
2. **`ConexionBot.java`:** Escucha en tiempo real los mensajes entrantes de los usuarios en Telegram, extrae el `chatId` y el texto del comando, y envía de vuelta la respuesta formateada.
3. **`LogicaBot.java`:** Interpreta el comando escrito por el usuario (`listar`, `buscar`, `autores`, `agregar`), valida que los parámetros tengan el formato esperado (por ejemplo, separando los campos con `|`) y construye los mensajes legibles para el chat.
4. **`ClienteApi.java`:** Realiza las peticiones HTTP hacia el **Servicio Principal** (`GET` públicos sin autenticación y `POST` codificando las credenciales en cabecera `Authorization: Basic ...`). Si el servicio en la nube tarda en responder o no está disponible, captura el error de red y devuelve un mensaje claro al usuario sin detener la ejecución del bot.

### Pasos para ejecutarlo localmente
1. Obtén el token de tu bot mediante **@BotFather** en Telegram.
2. Entra a la carpeta `bot-telegram/` y crea tus archivos locales a partir de las plantillas (están ignorados en `.gitignore` y no se suben al repositorio):
   ```bash
   cd bot-telegram
   cp token.txt.example token.txt
   cp credenciales.txt.example credenciales.txt
   ```
3. Pega el token en `token.txt` y configura `credenciales.txt` apuntando al servicio principal en Render:
   ```properties
   api_url=[https://servicio-principal.onrender.com](https://servicio-principal.onrender.com)
   usuario=biblioteca
   password=Biblioteca2026
   ```
4. Compila y ejecuta el bot:
   ```bash
   mvn -q compile exec:java
   ```
   *(Para probar en modo consola sin Telegram: `mvn -q compile exec:java -Dexec.args="--consola"`).*

### Comandos disponibles en Telegram

| Comando | Función |
| :--- | :--- |
| `listar` | Muestra el listado completo de libros y su multa por día |
| `buscar <id>` | Consulta un libro específico por ID (avisa si no existe) |
| `autores` | Lista los autores registrados junto con sus libros |
| `agregar Título \| Sección \| autorId \| año` | Registra un nuevo libro mediante `POST` autenticado (el año es opcional) |

---

## Notas de despliegue y pruebas

- **Base de datos:** MySQL serverless alojada en **TiDB Cloud**.
- **Servicios web:** Desplegados en **Render** mediante los archivos `Dockerfile` de cada módulo. En el plan gratuito de Render los servicios se suspenden tras 15 minutos sin tráfico; antes de realizar pruebas en vivo, abrir `https://biblioteca-auxiliar.onrender.com/tarifas` y `https://servicio-principal.onrender.com/libros` para activarlos.

```bash
URL=[https://servicio-principal.onrender.com](https://servicio-principal.onrender.com)
```


