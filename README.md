# Proyecto integrador: Biblioteca

Aplicación con tres piezas que se comunican por HTTP:

```
Alumno en Telegram
   -> Bot de Telegram en Java (corre en mi computadora)
      -> Servicio principal (Spring Boot + MySQL, en la nube)
         -> Servicio auxiliar de multas (Spring Boot, sin base de datos, en la nube)
```

El bot solo le habla al servicio principal. El principal le pregunta la multa al auxiliar y la incluye en la respuesta de cada libro.

## Datos de entrega

| Dato | Valor |
|---|---|
| Repositorio | `https://github.com/<TU_USUARIO>/<TU_REPO>` |
| URL servicio principal | `https://<TU-SERVICIO-PRINCIPAL>.up.railway.app` |
| URL servicio auxiliar | `https://<TU-SERVICIO-AUXILIAR>.up.railway.app` |
| Username del bot | `@<TU_BOT>` |

> Completa los valores entre `< >` cuando tengas los servicios desplegados.

## Credenciales de prueba (Basic Auth)

| Usuario | Contraseña |
|---|---|
| `biblioteca` | `Biblioteca2026` |

Se configuran con las variables de entorno `APP_USER` y `APP_PASS` del servicio principal. Solo protegen las escrituras (POST); los GET son públicos.

## Tarifa de multa por sección (por día de atraso)

| Sección | Multa por día |
|---|---|
| Infantil | $3 |
| Juvenil | $4 |
| General | $5 |
| Referencia | $10 |

Ejemplo: sección Infantil con 3 días de atraso -> `multaPorDia: 3`, `multaTotal: 9`.

## Estructura del repositorio

```
servicio-principal/   Spring Boot + JPA + MySQL + Basic Auth
servicio-auxiliar/    Spring Boot, cálculo de multas (sin base de datos)
bot-telegram/         Bot de Telegram en Java
```

## API del servicio principal

| Método | Ruta | Acceso | Respuestas |
|---|---|---|---|
| GET | `/libros` | público | 200 |
| GET | `/libros/{id}` | público | 200, 404 si no existe |
| GET | `/autores` | público | 200 (autores con sus libros) |
| GET | `/autores/{id}/libros` | público | 200, 404 si el autor no existe |
| POST | `/libros` | Basic Auth | 201, 400 si faltan datos, 401 sin credenciales o con credenciales malas |
| POST | `/autores` | Basic Auth | 201, 400, 401 |
| GET | `/salud` | público | 200 |

Cuerpo del `POST /libros`:

```json
{ "titulo": "Rayuela", "seccion": "General", "autorId": 1, "anio": 1963 }
```

Ejemplo de respuesta de un libro (la multa viene del servicio auxiliar):

```json
{ "id": 1, "titulo": "Cien años de soledad", "seccion": "General", "anio": 1967,
  "autorId": 1, "autorNombre": "Gabriel García Márquez", "multaPorDia": 5 }
```

Si el auxiliar no responde, el libro se devuelve igual pero **sin** el campo `multaPorDia`.

## API del servicio auxiliar (2 endpoints)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/multa?seccion=Infantil&diasAtraso=3` | `{"seccion":"Infantil","diasAtraso":3,"multaPorDia":3,"multaTotal":9}` |
| GET | `/tarifas` | Tarifas configuradas por sección |

## Variables de entorno

**Servicio principal**

| Variable | Para qué sirve |
|---|---|
| `DB_URL` | URL JDBC de MySQL. En Railway: `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USER` | Usuario de MySQL (en Railway: `${{MySQL.MYSQLUSER}}`) |
| `DB_PASS` | Contraseña de MySQL (en Railway: `${{MySQL.MYSQLPASSWORD}}`) |
| `APP_USER` | Usuario del Basic Auth |
| `APP_PASS` | Contraseña del Basic Auth |
| `AUXILIAR_URL` | URL pública del servicio auxiliar (sin `/` al final) |
| `PORT` | Puerto (la nube lo asigna sola) |

**Servicio auxiliar:** solo `PORT` (opcional).

## Correr todo en local

Requisitos: Java 17 y Maven. Para el principal, un MySQL local.

```bash
# 1. Servicio auxiliar (puerto 8081)
cd servicio-auxiliar
mvn spring-boot:run

# 2. Servicio principal (puerto 8080); en otra terminal
cd servicio-principal
export DB_USER=root DB_PASS=tu_password_de_mysql
export APP_USER=biblioteca APP_PASS=Biblioteca2026
mvn spring-boot:run
```

En Windows (PowerShell) usa `$env:APP_USER="biblioteca"` en lugar de `export`.

## Cómo correr el bot

1. Crea tu bot con **@BotFather** en Telegram y copia el token.
2. Entra a `bot-telegram/` y crea tus archivos locales a partir de los ejemplos:
   ```bash
   cd bot-telegram
   cp token.txt.example token.txt                 # pega tu token dentro
   cp credenciales.txt.example credenciales.txt   # usuario, password y api_url
   ```
   `token.txt` y `credenciales.txt` están en `.gitignore`: **no se suben a GitHub**.
3. En `credenciales.txt` pon la URL pública de tu servicio principal en `api_url`.
4. Ejecuta:
   ```bash
   mvn -q compile exec:java
   ```
   Para probar sin Telegram: `mvn -q compile exec:java -Dexec.args="--consola"`.

### Comandos del bot

| Comando | Qué hace |
|---|---|
| `listar` | Lista los libros |
| `buscar <id>` | Muestra un libro (mensaje claro si no existe) |
| `autores` | Autores con sus libros |
| `agregar Título \| Sección \| autorId \| año` | Crea un libro con el POST (el año es opcional) |

Si la API no responde, el bot contesta con un mensaje claro en lugar de fallar.

## Despliegue en la nube (Railway)

Un solo proyecto de Railway con tres servicios: **MySQL**, **auxiliar** y **principal**. Cada servicio Spring incluye su `Dockerfile`, que Railway detecta automáticamente.

1. Sube este repo a tu GitHub.
2. En Railway crea un proyecto vacío y agrega el servicio **MySQL** (*Create > Database > MySQL*).
3. Agrega el servicio **auxiliar** (*Create > GitHub Repo*), con *Root Directory* = `/servicio-auxiliar`, y genera su dominio público (*Settings > Networking > Generate Domain*).
4. Agrega el servicio **principal** con *Root Directory* = `/servicio-principal`, las variables de la tabla anterior (`AUXILIAR_URL` = dominio público del auxiliar, sin `/` al final) y genera su dominio público.
5. Verifica `https://<principal>/libros` en el navegador.

Nota: en el plan gratuito los servicios pueden "dormirse" por inactividad y tardar en despertar. Abre las dos URL unos minutos antes de la revisión (primero la del auxiliar).

## Pruebas con curl (equivalentes a Postman)

```bash
URL=https://<TU-SERVICIO-PRINCIPAL>.up.railway.app

curl $URL/libros                       # 200
curl $URL/libros/1                     # 200
curl -i $URL/libros/9999               # 404
curl $URL/autores/1/libros             # 200

NUEVO='{"titulo":"Rayuela","seccion":"General","autorId":1,"anio":1963}'
curl -i -X POST $URL/libros -H "Content-Type: application/json" -d "$NUEVO"                               # 401
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:mal -d "$NUEVO"             # 401
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:Biblioteca2026 -d "$NUEVO" # 201
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:Biblioteca2026 -d '{}'      # 400
```
