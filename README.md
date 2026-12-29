# Gestión Comercial — CRM

![CI](https://github.com/laura0503/GestionComerciall/actions/workflows/ci.yml/badge.svg)

Aplicación de gestión para un **estudio de decoración e interiorismo**, con backend en **Spring Boot** y **arquitectura hexagonal**, y frontend en **Angular** (`frontend/`). Recoge los clientes del estudio, sus personas de contacto, los proyectos de decoración (con sus fases, presupuesto y fecha de entrega), los espacios que se decoran en cada proyecto (el salón, un dormitorio, un local entero...) con sus colores, y las citas (visitas, reuniones, llamadas y entregas).

La versión actual implementa cinco módulos de negocio relacionados entre sí (**Clientes**, **Contactos**, **Proyectos**, **Espacios** y **Citas**) y un módulo de **Usuarios** que protege la API con **Spring Security y JWT**.

El proyecto está en plena **migración a microservicios**: **Clientes** (`cliente-service`, puerto 8081) y **Citas** (`cita-service`, puerto 8082) ya son servicios independientes, cada uno con su propia base de datos. Usuarios, contactos y proyectos siguen en el monolito (puerto 8080). Delante de todos hay un **API Gateway** (puerto 8000), la única puerta de entrada para el cliente. Ver [Microservicios](#microservicios).

> **Estado:** en desarrollo activo. Consulta la [hoja de ruta](#hoja-de-ruta) para ver las funcionalidades previstas.

---

## Índice

- [Stack tecnológico](#stack-tecnológico)
- [Puesta en marcha](#puesta-en-marcha)
- [Seguridad](#seguridad)
- [Auditoría](#auditoría)
- [Microservicios](#microservicios)
- [Kubernetes](#kubernetes)
- [Arquitectura hexagonal](#arquitectura-hexagonal)
- [Modelo de datos](#modelo-de-datos)
- [API REST](#api-rest)
- [Reglas de validación y errores](#reglas-de-validación-y-errores)
- [Pruebas](#pruebas)
- [Hoja de ruta](#hoja-de-ruta)
- [Limitaciones conocidas](#limitaciones-conocidas)

---

## Stack tecnológico

| Tecnología | Versión | Uso |
| --- | --- | --- |
| Java | 25 | Lenguaje de desarrollo |
| Spring Boot | 4.2.0 | Framework principal (solo en la capa de infraestructura) |
| Spring Web MVC | — | Exposición de la API REST |
| Spring Data JPA | — | Persistencia y consultas (adaptadores de salida) |
| RestClient (Spring) | — | Comunicación HTTP entre el monolito y los microservicios |
| Spring Cloud Gateway (WebMVC) | 2026.0.0 | API Gateway: punto de entrada único que reenvía cada petición a su servicio |
| PostgreSQL | 17 | Base de datos de la aplicación |
| Docker Compose | — | Arranque de todos los contenedores (PostgreSQL, Kafka y los servicios) |
| Kubernetes + kind | — | Despliegue de toda la aplicación en un clúster, probado en el CI con kind |
| Apache Kafka | 4.4 | Eventos entre microservicios (modo KRaft, sin ZooKeeper) |
| Kafka UI (kafbat) | 1.5 | Web para ver los topics y los eventos de Kafka |
| Flyway | 12 | Migraciones versionadas del esquema de cada base de datos |
| Testcontainers | 2 | PostgreSQL real en Docker para los tests de integración |
| Spring Security + OAuth2 Resource Server | — | Autenticación con tokens JWT y autorización por roles |
| BCrypt | — | Cifrado de contraseñas |
| springdoc-openapi | 3.2.1 | Documentación interactiva de la API (Swagger UI) |
| JUnit 5 + Mockito | — | Tests unitarios |
| MockMvc | — | Tests de integración de la API |
| Maven | — | Gestión de dependencias y construcción |

---

## Puesta en marcha

### Requisitos

- JDK 25
- Docker con Docker Compose (en Windows sirve Docker Engine dentro de WSL 2, sin Docker Desktop)
- No es necesario instalar Maven: el proyecto incluye Maven Wrapper (`mvnw`).

### Ejecución

**1. Configurar las credenciales.** Copia `.env.example` como `.env` en la raíz del proyecto y rellena sus valores. El archivo `.env` está excluido del control de versiones, de modo que las credenciales nunca se suben al repositorio.

| Variable | Uso |
| --- | --- |
| `DB_USER`, `DB_PASSWORD` | Usuario y contraseña de PostgreSQL |
| `JWT_SECRETO` | Clave con la que se firman los tokens (mínimo 32 caracteres) |
| `JWT_MINUTOS_VALIDEZ` | Minutos que dura el token (opcional, 15 por defecto) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer usuario administrador, que se crea automáticamente al arrancar si no existe |

```bash
cp .env.example .env
```

**2. Arrancar PostgreSQL** (desde la raíz del proyecto):

```bash
docker compose up -d
```

PostgreSQL crea las tres bases de datos solo, la primera vez que arranca: `gestiondb` (por `POSTGRES_DB`), `clientedb` y `citadb` (con los scripts `docker/init-clientedb.sql` y `docker/init-citadb.sql`).

> **Si tu volumen `pgdata` es anterior a los microservicios**, los scripts no se ejecutan (PostgreSQL solo los lanza con el volumen vacío). En ese caso, crea a mano una vez la base de datos que falte:
>
> ```bash
> docker exec gestionComercial sh -c 'psql -U "$POSTGRES_USER" -d gestiondb -c "CREATE DATABASE clientedb;"'
> docker exec gestionComercial sh -c 'psql -U "$POSTGRES_USER" -d gestiondb -c "CREATE DATABASE citadb;"'
> ```

**3. Instalar la librería de auditoría** (los servicios la usan como dependencia; solo hace falta repetirlo si cambia `libs/auditoria`). `.\arrancar.ps1 -SoloBD` ya lo hace:

```bash
./mvnw -f libs/auditoria/pom.xml install -Dmaven.test.skip=true      # Linux / macOS
.\mvnw.cmd -f libs/auditoria/pom.xml install "-Dmaven.test.skip=true"  # Windows (PowerShell)
```

**4. Arrancar los servicios**, cada uno en su terminal (primero `cliente-service`, porque los demás le preguntan por los clientes, y el gateway el último):

```bash
# Linux / macOS
./mvnw -f microservicios/cliente-service/pom.xml spring-boot:run     # cliente-service (8081)
./mvnw spring-boot:run                                                # monolito (8080)
./mvnw -f microservicios/cita-service/pom.xml spring-boot:run   # cita-service (8082)
./mvnw -f microservicios/api-gateway/pom.xml spring-boot:run         # api-gateway (8000)

# Windows (PowerShell)
.\mvnw.cmd -f microservicios/cliente-service/pom.xml spring-boot:run
.\mvnw.cmd spring-boot:run
.\mvnw.cmd -f microservicios/cita-service/pom.xml spring-boot:run
.\mvnw.cmd -f microservicios/api-gateway/pom.xml spring-boot:run
```

| Servicio | URL | Qué contiene |
| --- | --- | --- |
| **`api-gateway`** | **`http://localhost:8000`** | **La entrada para el cliente**: reenvía cada petición al servicio que toca |
| Monolito | `http://localhost:8080` | Usuarios (login), contactos y proyectos |
| `cliente-service` | `http://localhost:8081` | Clientes |
| `cita-service` | `http://localhost:8082` | Citas |

El cliente solo necesita el **8000**. Ejecutando con Maven, los otros puertos están abiertos para poder probar cada servicio por separado; en Docker, en cambio, están cerrados (ver abajo).

### Ejecución completa con Docker (sin instalar Java)

Todo el sistema también se puede ejecutar en contenedores. Cada servicio tiene su `Dockerfile` (el del monolito en la raíz y el de cada microservicio en su carpeta): compilan el proyecto en una primera etapa (Maven + JDK) y lo ejecutan en una imagen ligera que solo contiene el JRE.

**En Windows, lo más cómodo son los scripts de la raíz:**

```powershell
.\arrancar.ps1           # construye las imágenes, arranca todo y espera a que esté listo
.\arrancar.ps1 -SoloBD   # solo PostgreSQL y Kafka (para ejecutar los servicios desde el IDE)
.\parar.ps1              # para todo (los datos de PostgreSQL se conservan)
```

`arrancar.ps1` comprueba que existe el `.env`, mantiene WSL despierto (ver el aviso de abajo), lanza Docker Compose y muestra las direcciones. Por debajo ejecuta:

```bash
docker compose --profile app up -d --build --wait
```

Este comando arranca **siete contenedores**: PostgreSQL, **Kafka**, **Kafka UI**, el monolito, `cliente-service`, `cita-service` y `api-gateway`. Cada contenedor tiene un **healthcheck**: Docker pregunta cada 10 segundos a su `/actuator/health` si está listo, y los servicios arrancan **en orden**, cuando de los que dependen ya están listos de verdad (PostgreSQL → `cliente-service` → monolito y `cita-service` → `api-gateway`). Con `docker compose --profile app up -d --wait`, el comando no termina hasta que los cinco están `healthy`. Sin `--profile app`, `docker compose up -d` arranca solo PostgreSQL, Kafka y Kafka UI, para desarrollar ejecutando los servicios con Maven o desde el IDE.

**Solo el gateway está abierto.** En Docker, los únicos puertos accesibles desde fuera son el `8000` (`api-gateway`), el `5433` (PostgreSQL), el `9092` (Kafka) y el `8090` (Kafka UI). El monolito, `cliente-service` y `cita-service` no publican su puerto: solo se llega a ellos desde dentro de la red de Docker, así que nadie puede saltarse el gateway ni llamar a los `/internal/**` desde fuera.

> **En Windows con Docker dentro de WSL:** si no hay ninguna terminal de Ubuntu abierta, Windows puede apagar WSL a los pocos minutos y con él todos los contenedores (salen como `Exited (143)` o `(255)`). `arrancar.ps1` lo evita dejando un proceso oculto que mantiene WSL despierto; `parar.ps1` lo cierra. Si arrancas sin el script, mantén una terminal de Ubuntu abierta.

Dentro de Docker, los servicios se encuentran **por su nombre**, no por `localhost` (dentro de un contenedor, `localhost` es el propio contenedor). Por eso `docker-compose.yml` cambia las direcciones con variables de entorno:

| Contenedor | Variable | Valor en Docker | Valor en local (`application.properties`) |
| --- | --- | --- | --- |
| `app` (monolito) | `CLIENTESERVICE_URL` | `http://cliente-service:8081` | `http://localhost:8081` |
| `cliente-service` | `GESTIONCOMERCIAL_URL` | `http://app:8080` | `http://localhost:8080` |
| `cliente-service` | `CITASERVICE_URL` | `http://cita-service:8082` | `http://localhost:8082` |
| `cita-service` | `CLIENTESERVICE_URL` | `http://cliente-service:8081` | `http://localhost:8081` |
| `api-gateway` | `GESTIONCOMERCIAL_URL`, `CLIENTESERVICE_URL`, `CITASERVICE_URL` | `http://app:8080`, `http://cliente-service:8081`, `http://cita-service:8082` | `http://localhost:8080`, `8081`, `8082` |

Spring convierte cada variable en su propiedad (quita los guiones, cambia los puntos por `_` y pasa todo a mayúsculas): `CLIENTESERVICE_URL` sustituye a `cliente-service.url`.

Para parar los servicios sin parar PostgreSQL: `docker compose --profile app stop api-gateway app cliente-service cita-service`.

### Documentación interactiva (Swagger)

Con la aplicación arrancada, la documentación de **los tres servicios** está en una sola página:

- **Swagger UI:** `http://localhost:8000/swagger-ui.html`

Arriba a la derecha, el desplegable **Select a definition** cambia de servicio:

| Definición | Especificación OpenAPI (JSON) | La genera |
| --- | --- | --- |
| Monolito (login, contactos, proyectos) | `http://localhost:8000/v3/api-docs` | El monolito |
| `cliente-service` | `http://localhost:8000/docs/cliente-service` | `cliente-service` (`/v3/api-docs`), a través del gateway |
| `cita-service` | `http://localhost:8000/docs/cita-service` | `cita-service` (`/v3/api-docs`), a través del gateway |

Cómo está montado:

- Cada microservicio publica **solo el JSON** de su documentación (`springdoc-openapi-starter-webmvc-api`, sin página). La página de Swagger la sirve el monolito y lee los tres JSON (`springdoc.swagger-ui.urls`).
- El gateway reenvía `/docs/cliente-service` y `/docs/cita-service` al `/v3/api-docs` de cada servicio (filtro `SetPath`).
- Las tres documentaciones declaran como servidor `/`, así que **Try it out** envía siempre las peticiones al gateway (8000), también en Docker, donde los puertos 8081 y 8082 están cerrados.
- Solo se documenta la API pública (`/api/**`): los `/internal/**` no aparecen.
- El mismo token sirve para los tres: se pega una vez en **Authorize**.

### Estado de la aplicación (Actuator)

`GET http://localhost:8080/actuator/health` devuelve `{"status":"UP"}` si la aplicación y la base de datos funcionan. Es público y no muestra detalles internos; lo usan herramientas como Docker o Kubernetes para saber si un servicio está vivo.

### Perfiles

| Perfil | Cuándo | Diferencia |
| --- | --- | --- |
| `dev` | Por defecto al arrancar en local | Muestra en el log el SQL que lanza Hibernate |
| `prod` | En el contenedor Docker (`SPRING_PROFILES_ACTIVE=prod`) | Sin SQL en el log |

El monolito, `cliente-service` y `cita-service` funcionan igual: un `application.properties` común y un `application-dev.properties` solo con lo que cambia en desarrollo.

Desde Swagger UI se pueden probar las peticiones directamente desde el navegador. Como la API está protegida, primero hay que obtener un token (ver [Seguridad](#seguridad)) y pegarlo en el botón **Authorize**.

### Base de datos

La aplicación usa **PostgreSQL 17** en un contenedor Docker definido en `docker-compose.yml`. Spring Boot lee las credenciales del mismo archivo `.env` que usa Docker (`spring.config.import`), así que se configuran en un único sitio.

| Parámetro | Valor |
| --- | --- |
| Host y puerto | `localhost:5433` (se usa el 5433 para no chocar con un PostgreSQL instalado localmente en el 5432) |
| Bases de datos | `gestiondb` (monolito), `clientedb` (`cliente-service`) y `citadb` (`cita-service`), en el mismo PostgreSQL |
| Usuario / contraseña | Los definidos en `.env` (`DB_USER`, `DB_PASSWORD`) |

Cada servicio usa **solo su propia base de datos**: ninguno lee la base de datos de otro. Cuando necesitan datos de otro servicio, los piden por HTTP. Las tablas `clientes` y `citas` que quedaron en `gestiondb` tras la migración se eliminaron (antes se guardó una copia con `pg_dump`).

Los datos se guardan en el volumen de Docker `pgdata`, de modo que **se conservan aunque se borre el contenedor**.

#### Migraciones con Flyway

Las tablas **no las crea Hibernate**: cada servicio tiene sus scripts SQL versionados en `src/main/resources/db/migration` (`V1__...sql`, `V2__...sql`...). Al arrancar, **Flyway** ejecuta en orden los que todavía no se han aplicado y los apunta en la tabla `flyway_schema_history` de esa base de datos. Hibernate queda en `ddl-auto=validate`: solo comprueba que las tablas coinciden con las entidades y, si no coinciden, la aplicación no arranca.

| Servicio | Base de datos | Migraciones |
| --- | --- | --- |
| Monolito | `gestiondb` | `V1`: `usuarios`, `contacto` y `oportunidad` (con la clave foránea `oportunidad → contacto`) · `V2`: `copia_empresas` · `V3`: columna `activo` en `usuarios` · `V4`: `refresh_tokens` · `V5`: auditoría en `contacto` y `oportunidad` · `V6`: `oportunidad` pasa a llamarse `proyecto` (columnas `presupuesto` y `fecha_entrega`, fases nuevas) · `V7`: `copia_empresas` → `copia_clientes` y `empresa_id` → `cliente_id` · `V8`: `espacio` (clave foránea a `proyecto` con `ON DELETE CASCADE`) · `V9`: roles `ADMIN`, `DISENADOR` (antes `COMERCIAL`) y `MONTADOR` |
| `cliente-service` | `clientedb` | `V1`: `empresas` · `V2`: auditoría en `empresas` · `V3`: `empresas` pasa a llamarse `clientes` · `V4`: fuera `sector` y `estado`, dentro `telefono` y `email` |
| `cita-service` | `citadb` | `V1`: `actividades` · `V2`: `copia_empresas` · `V3`: auditoría en `actividades` · `V4`: `actividades` pasa a llamarse `citas` (tipos nuevos) · `V5`: `copia_empresas` → `copia_clientes` y `empresa_id` → `cliente_id` · `V6`: `responsable` en `citas` |

Cada `V1` reproduce el esquema que había creado Hibernate antes de usar Flyway. Las bases de datos que ya existían se marcaron como versión 1 sin ejecutar nada (`spring.flyway.baseline-on-migrate=true`), así que sus datos no se tocaron. En una base de datos vacía (un volumen nuevo o los tests), la `V1` se ejecuta desde cero.

Para cambiar una tabla se añade una migración nueva con el número siguiente, en el mismo commit que el cambio de la entidad. **Una migración ya aplicada no se modifica nunca**: Flyway guarda su *checksum* y, si cambia, no arranca.

| Comando | Efecto |
| --- | --- |
| `docker compose up -d` | Arranca PostgreSQL en segundo plano |
| `docker compose down` | Detiene y elimina el contenedor (los datos se conservan) |
| `docker compose down -v` | Elimina también el volumen: **borra todos los datos** |
| `docker exec -it gestionComercial psql -U <usuario> -d gestiondb` | Abre la consola SQL de PostgreSQL |

Los tests usan su propio PostgreSQL temporal ([Testcontainers](#pruebas)), así que nunca modifican estos datos.

---

## Seguridad

La API está protegida con **Spring Security** y **tokens JWT**. Todas las peticiones, salvo el login y la documentación, necesitan un token válido.

### Flujo

```
1. POST /api/auth/login { email, password }  ──►  { token, refreshToken, email, rol }
2. Cualquier petición + cabecera "Authorization: Bearer <token>"
3. Spring Security valida la firma y la caducidad del token  ──►  sin token o token no válido: 401
4. Lee el rol del token y aplica las reglas                   ──►  sin permiso: 403
5. El token caduca a los 15 minutos  ──►  POST /api/auth/refresh { refreshToken }  ──►  token y refreshToken NUEVOS
6. POST /api/auth/logout { refreshToken }  ──►  la sesión se cierra: ya no se puede renovar
```

**Dos tokens:**

| | Token (JWT) | Refresh token |
| --- | --- | --- |
| Para qué | Llamar a la API (cabecera `Authorization`) | Pedir un token nuevo **sin escribir la contraseña** |
| Dura | **15 minutos** (`jwt.minutos-validez`, configurable con `JWT_MINUTOS_VALIDEZ`) | **7 días** (`jwt.dias-refresh`) |
| Dónde se guarda | Solo lo tiene el cliente | El cliente, y su **hash SHA-256** en la tabla `refresh_tokens` (migración `V4`) |
| Se puede anular | No: caduca solo, a los 15 minutos | Sí: al usarlo (cada uno sirve **una sola vez**), con el logout, al desactivar al usuario o al cambiar su contraseña |

Si roban un token, solo sirve hasta que caduca (15 minutos como mucho). Si roban un refresh token y el usuario legítimo lo usa antes, el robado ya no vale. Los tres servicios comprueban la caducidad con un margen de reloj de 5 segundos (por defecto, Spring da 60).

### Roles y permisos

| Acción | Sin token | `MONTADOR` | `DISENADOR` | `ADMIN` |
| --- | --- | --- | --- | --- |
| `POST /api/auth/login` | ✅ | ✅ | ✅ | ✅ |
| Swagger UI y `/v3/api-docs` | ✅ | ✅ | ✅ | ✅ |
| `GET /internal/**` (solo entre servicios; desde el gateway, `404`) | ✅ | ✅ | ✅ | ✅ |
| Consultar datos | 401 | ✅ | ✅ | ✅ |
| Crear y modificar datos | 401 | 403 | ✅ | ✅ |
| Borrar contactos y espacios | 401 | 403 | ✅ | ✅ |
| Borrar cualquier otro recurso (`DELETE`) | 401 | 403 | 403 | ✅ |
| Crear usuarios (`POST /api/auth/registro`) | 401 | 403 | 403 | ✅ |
| Gestionar usuarios (`/api/usuarios`: listar, cambiar rol, activar y desactivar) | 401 | 403 | 403 | ✅ |
| Ver el equipo para asignar citas (`GET /api/usuarios/equipo`) | 401 | 403 | ✅ | ✅ |
| Cambiar la propia contraseña (`PATCH /api/usuarios/yo/password`) | 401 | ✅ | ✅ | ✅ |

El primer `ADMIN` se crea automáticamente al arrancar con los datos de `ADMIN_EMAIL` y `ADMIN_PASSWORD`. A partir de ahí, solo un administrador puede dar de alta usuarios nuevos; si no se indica rol, el usuario se crea como `MONTADOR`, el de menos permisos.

Los roles son tres: `ADMIN` (dirección), `DISENADOR` (diseñadores del estudio) y `MONTADOR` (montaje en obra).

Estas reglas son **las mismas en los tres servicios**. El login solo existe en el monolito, pero el token que devuelve sirve también para `cliente-service` y `cita-service`.

### Detalles de implementación

- **Contraseñas cifradas con BCrypt.** Nunca se guardan ni se devuelven en texto plano.
- **Tokens JWT firmados con HS256** usando `JWT_SECRETO`. Contienen el email (`sub`), el rol (`rol`) y la fecha de caducidad (15 minutos por defecto). El servidor no guarda sesiones (*stateless*): cada petición se valida por su firma.
- **Errores de seguridad con el formato común.** Los 401 y 403 que genera Spring Security antes de llegar a los controladores se devuelven con el mismo JSON que el resto de errores (`RespuestaErrorSeguridad`).
- **Clave y algoritmo en un solo sitio** (`config/JwtConfig`): el mismo `SecretKey` se usa para firmar y para validar los tokens.
- **Mismo mensaje para email inexistente y contraseña incorrecta** (`401 Email o contraseña incorrectos`), para no revelar qué emails están registrados.
- **Encaje en la arquitectura hexagonal:** el módulo `usuario` define los puertos `CifradorPasswordPort` y `GeneradorTokenPort`, implementados en infraestructura por `BCryptCifradorAdapter` y `JwtGeneradorTokenAdapter`. Las reglas de acceso viven en `config/SecurityConfig`, de modo que los controladores de negocio no cambian.
- **Seguridad compartida con `cliente-service`.** El monolito **firma** los tokens; `cliente-service` solo los **comprueba**, con la misma clave (`JWT_SECRETO`) y el mismo algoritmo. Cuando el monolito llama a `cliente-service`, **reenvía el token** de la persona que hizo la petición (*token relay*, en `config/ClienteServiceClientConfig`).

### Usar el token en Swagger

1. Ejecutar `POST /api/auth/login` con el email y la contraseña.
2. Copiar el valor de `token` de la respuesta.
3. Pulsar **Authorize**, pegar el token y confirmar. Swagger lo enviará en todas las peticiones.

---

## Auditoría

Cada fila de `clientes`, `contacto`, `proyecto` y `citas` guarda **quién la creó, quién la modificó por última vez y cuándo**. Los valores los rellena Spring Data JPA al guardar; el usuario es el email del token JWT, o `sistema` si no hay usuario (por ejemplo, al procesar un evento de Kafka).

| Columna | Valor |
| --- | --- |
| `creado_por` / `creado_en` | Quién y cuándo la creó. No cambian nunca (`updatable = false`) |
| `modificado_por` / `modificado_en` | Quién y cuándo la modificó por última vez. Al crearla, coinciden con los de creación |

El código está en una **librería común**, `libs/auditoria`, que usan el monolito, `cliente-service` y `cita-service` en vez de tener cada uno su copia:

| Pieza | Qué hace |
| --- | --- |
| `EntidadAuditada` | Clase base (`@MappedSuperclass`) con las cuatro columnas. Las entidades la heredan: `ContactoEntity extends EntidadAuditada` |
| `AuditoriaAutoConfiguration` | Activa la auditoría (`@EnableJpaAuditing`) y define quién es el usuario actual. Es una **auto-configuración** registrada en `META-INF/spring/...AutoConfiguration.imports`: basta con añadir la dependencia para que funcione, como un `spring-boot-starter`. Un servicio puede definir su propio `AuditorAware` y sustituir al de la librería (`@ConditionalOnMissingBean`) |

La librería solo contiene código técnico; el dominio de cada servicio no se comparte. Las columnas las crea cada servicio en **su** base de datos con su propia migración de Flyway. La librería tiene versión propia (`1.0.0`) y se instala con `mvn install` antes de compilar los servicios: en local, en cada `Dockerfile` y en el CI.

Las columnas de auditoría no se devuelven en la API; se consultan en la base de datos.

---

## Microservicios

Los módulos de clientes y de citas se han separado del monolito y son **aplicaciones independientes**, en `microservicios/cliente-service` y `microservicios/cita-service`, cada una con su propio `pom.xml`, su propia clase `main`, su propio puerto y su propia base de datos.

Contactos y proyectos siguen juntos en el monolito a propósito: un proyecto apunta a un contacto (clave foránea), y separarlos obligaría a comprobar esa relación por HTTP en cada operación. Las citas, en cambio, solo dependen del cliente, así que eran las más fáciles de sacar.

```
                                 Cliente
                                    │  (solo conoce el 8000)
                                    ▼
                           api-gateway (8000)
                 ┌──────────────────┼──────────────────────┐
                 ▼                  ▼                      ▼
          Monolito (8080)    cliente-service (8081)   cita-service (8082)
          ├── usuario        └── cliente              └── cita
          ├── contacto              │                        │
          └── proyecto       clientedb               citadb
                │
            gestiondb

Quién llama           A quién               Para qué
Monolito          ──► cliente-service       ¿existe el cliente?  (reenvía el token)
cita-service ──► cliente-service       ¿existe el cliente?  (reenvía el token)
cliente-service   ──► Monolito              ¿tiene contactos / proyectos?  (/internal, sin token)
cliente-service   ──► cita-service     ¿tiene citas?                (/internal, sin token)
```

### API Gateway

`microservicios/api-gateway` es una aplicación Spring Boot con **Spring Cloud Gateway (WebMVC)**. No tiene lógica de negocio ni base de datos: mira la URL de cada petición y la reenvía al servicio que corresponde. Las rutas están en su `application.yml`, sin código Java.

El gateway prueba las rutas **en orden** y usa la primera que encaja, así que las más concretas van primero:

| Orden | URL | Servicio |
| --- | --- | --- |
| 1 | `/api/clientes/*/citas` | `cita-service` |
| 2 | `/api/clientes/*/contactos`, `/api/clientes/*/proyectos` | Monolito |
| 3 | `/api/clientes`, `/api/clientes/**` | `cliente-service` |
| 4 | `/api/citas`, `/api/citas/**` | `cita-service` |
| 5 | `/api/auth/**`, `/api/contactos/**`, `/api/proyectos/**`, Swagger | Monolito |
| 6 | `/docs/cliente-service`, `/docs/cita-service` | El `/v3/api-docs` de cada microservicio |

- **No toca la seguridad.** Reenvía la cabecera `Authorization` tal cual; cada servicio sigue comprobando el token. El gateway no conoce `JWT_SECRETO`.
- **Esconde los `/internal/**`.** No tienen ruta, así que desde fuera responden `404`. Solo los usan los servicios entre sí, directamente.
- **Tests de rutas.** `GatewayRutasTest` comprueba a qué servicio va cada URL, que `/internal` da `404` y que un servicio que no contesta da `504` (ver [Pruebas](#pruebas)).

### Cómo se comunican

Los servicios se comunican de dos formas: con **eventos de Kafka** cuando solo necesitan enterarse de algo que ha pasado, y por **HTTP** cuando necesitan una respuesta en el momento para decidir algo.

#### Eventos (Kafka)

| Topic | Publica | Eventos | Escucha |
| --- | --- | --- | --- |
| `clientes` (3 particiones, **compactado**) | `cliente-service` | `ClienteCreado`, `ClienteActualizado`, `ClienteBorrado` (clave: el id del cliente, para que los de un mismo cliente lleguen en orden) Monolito (grupo `gestion-comercial`) y `cita-service` (grupo `cita-service`): cada uno mantiene su **copia local** de los clientes (tabla `copia_clientes`, id y nombre, en su propia base de datos) |

El monolito y `cita-service` ya **no preguntan a `cliente-service`** si un cliente existe o cómo se llama: miran su copia. Por eso los contactos, los proyectos y las citas **siguen funcionando aunque `cliente-service` esté caído**. Como cada servicio es un **grupo** distinto, los dos reciben todos los eventos, cada uno a su ritmo. A cambio, la copia puede ir unos milisegundos por detrás (*consistencia eventual*).

- **Carga inicial:** `POST /api/clientes/republicar` (solo ADMIN) vuelve a publicar todos los clientes como `ClienteActualizado`, página a página. Se usó una vez para los clientes creadas antes de Kafka. `cita-service` ya no la necesitó: al ser un consumidor nuevo, leyó el topic compactado desde el principio y rellenó su copia solo.
- **Topic compactado:** Kafka guarda para siempre el último evento de cada cliente, así que un consumidor nuevo puede reconstruir todos los clientes leyendo el topic desde el principio.
- **Idempotente:** recibir dos veces el mismo evento no cambia nada (`save` por id).
- **Kafka UI** (`http://localhost:8090`) muestra los topics y cada evento.
- **Limitación:** si Kafka está caído justo al guardar un cliente, el cliente se guarda pero su evento se pierde (problema de la «doble escritura»). La solución estándar es el **patrón Outbox**, pendiente.

#### HTTP

| Quién pregunta | Qué necesita | Cómo |
| --- | --- | --- |
| `cliente-service` | Antes de borrar: si el cliente tiene contactos o proyectos | `GET 8080/internal/clientes/{id}/tiene-contactos` y `tiene-proyectos` (responden `true` o `false`) |
| `cliente-service` | Antes de borrar: si el cliente tiene citas | `GET 8082/internal/clientes/{id}/tiene-citas` |

Las llamadas se hacen con `RestClient` dentro de **adaptadores HTTP** (`infrastructure/http`). Gracias a la arquitectura hexagonal, la migración **solo ha cambiado adaptadores**: los servicios, los puertos y el dominio no se han tocado. Lo mismo pasó al cambiar HTTP por la copia local en el monolito: `ContactoService` y `ProyectoService` siguen usando el mismo puerto (`ClienteDeContactoPort`, `ClienteDeProyectoPort`), y solo se cambió el adaptador HTTP por uno que lee `copia_clientes`.

### Decisiones

- **Una base de datos por servicio.** Entre dos bases de datos no puede haber claves foráneas, así que contactos, proyectos y citas guardan solo el `clienteId`. La existencia del cliente la comprueba la aplicación, preguntando a `cliente-service`.
- **Endpoints internos sin llamada de vuelta.** Los `/internal/**` consultan directamente `existsByClienteId`. Si usaran los servicios (por ejemplo, `ContactoService.listarPorCliente`), el monolito volvería a preguntar a `cliente-service`, y se formaría un círculo. Lo mismo hace `cita-service`.
- **Si un servicio está caído, la operación falla (500).** Por ejemplo, si el monolito o `cita-service` no responden, `cliente-service` **no borra** el cliente: es más seguro no borrar que dejar contactos apuntando a un cliente que ya no existe.
- **Tests sin depender del otro servicio.** Los tests sustituyen los puertos HTTP por mocks (`@MockitoBean`), así que no necesitan otros servicios arrancados.

### Cómo se hizo la migración

Se siguió el **patrón estrangulador** (*strangler fig*): el microservicio fue quitándole trabajo al monolito poco a poco, sin un momento en el que la aplicación dejara de funcionar.

| Paso | Qué se hizo |
| --- | --- |
| 1 | Crear `cliente-service` con su base de datos `clientedb` y copiar los clientes |
| 2 | Contacto, proyecto y cita dejan de leer la tabla `clientes` y preguntan por HTTP |
| 3 | Sustituir `@ManyToOne ClienteEntity` por `Long clienteId` y borrar las claves foráneas en PostgreSQL |
| 4 | `cliente-service` pregunta al monolito antes de borrar un cliente |
| 5 | Proteger `cliente-service` con JWT y borrar el módulo `cliente` del monolito |

Las citas se migraron igual, ya con todo lo aprendido: `cita-service` con su base de datos `citadb`, la misma seguridad JWT, el endpoint interno `tiene-citas` trasladado del monolito al microservicio (ahora `cliente-service` pregunta a dos sitios antes de borrar) y, al final, el módulo `cita` borrado del monolito.

---

## Kubernetes

Además de Docker Compose, toda la aplicación se puede desplegar en **Kubernetes** con los manifiestos de la carpeta `k8s/`:

```bash
kubectl apply -k k8s/
```

```
k8s/
├── kustomization.yaml        Índice: qué se despliega y en qué namespace (gestioncomercial)
├── namespace.yaml
├── config.yaml               ConfigMap con la configuración común (perfil prod, dirección de Kafka)
├── infra/
│   ├── postgres.yaml         PostgreSQL 17 con las tres bases de datos y su disco (PVC)
│   └── kafka.yaml            Kafka 4.4 (KRaft, un nodo) con su disco (PVC)
└── servicios/
    ├── gestion-comercial.yaml    Monolito (8080)
    ├── cliente-service.yaml      8081
    ├── cita-service.yaml    8082
    └── api-gateway.yaml          8000
```

Cada servicio tiene un **Deployment** (qué imagen, cuántas copias, variables y recursos) y un **Service** (un nombre fijo dentro del clúster, como `cliente-service:8081`).

| Docker Compose | Kubernetes |
| --- | --- |
| Un servicio de `docker-compose.yml` | Deployment + Service |
| `environment:` y `.env` | ConfigMap `gestioncomercial-config` y Secret `gestioncomercial-secretos` |
| `healthcheck:` | Tres *probes* contra Actuator: `startupProbe` (espera a que arranque), `livenessProbe` (si deja de responder, se reinicia) y `readinessProbe` (si no está listo, no recibe tráfico) |
| Volúmenes `pgdata` y de Kafka | PersistentVolumeClaim de 1 GB cada uno |
| Solo el gateway publica su puerto | Todos los Services son internos; desde fuera se llega al gateway (en el CI, con `kubectl port-forward`) |

Las contraseñas **no están en el repositorio**: el Secret se crea aparte con `kubectl create secret` (en el CI, con valores aleatorios en cada ejecución). PostgreSQL y Kafka usan un Deployment con una sola réplica y estrategia `Recreate`; en producción serían un StatefulSet o servicios gestionados.

### Prueba en el CI con kind

[kind](https://kind.sigs.k8s.io/) crea un clúster de Kubernetes completo dentro de un contenedor de Docker. En cada pull request, el job `kubernetes (kind)` de GitHub Actions:

1. Crea el clúster, construye las cuatro imágenes y las carga en él (`imagePullPolicy: Never`: no se descargan de ningún registro).
2. Crea el Secret, despliega `k8s/` y espera a que todos los Pods estén listos.
3. A través del gateway: hace login como admin, crea un cliente y la consulta.
4. Borra el Pod de `cliente-service`, espera a que Kubernetes cree otro y comprueba que el cliente sigue ahí (los datos están en PostgreSQL, no en el Pod).
5. Si algo falla, muestra el estado de los Pods y los logs de cada servicio.

---

## Arquitectura hexagonal

El proyecto sigue una **arquitectura hexagonal (puertos y adaptadores)**. La lógica de negocio vive en un **núcleo de Java puro**, sin dependencias de Spring ni de JPA, y se comunica con el exterior a través de **puertos** (interfaces) que implementan los **adaptadores**.

```
                  ┌───────────────────── infraestructura ─────────────────────┐
                  │                                                           │
 Cliente HTTP ──► │  Controller + DTOs           Adaptadores JPA ──► Base de  │
   (JSON)         │  (adaptador de entrada)      (adaptadores de      datos   │
                  │        │                      salida)                     │
                  │        ▼                         ▲                        │
                  │  ┌──────────────────── núcleo ───┼──────────────┐         │
                  │  │  puertos in ──► Service ──► puertos out      │         │
                  │  │  (casos de uso)    │                         │         │
                  │  │                    ▼                         │         │
                  │  │               Modelo de dominio              │         │
                  │  │           (datos + reglas de negocio)        │         │
                  │  └──────────────────────────────────────────────┘         │
                  └───────────────────────────────────────────────────────────┘
```

**Todas las dependencias apuntan hacia dentro:** la infraestructura conoce el núcleo, pero el núcleo no conoce la infraestructura. Así, cambiar la base de datos o el framework web solo afecta a los adaptadores.

### Estructura de paquetes

Cada módulo es independiente y tiene la misma estructura, tanto en el monolito como en el microservicio:

```
GestionComerciall/
├── src/main/java/com/gestioncomercial/gestion_comercial/     MONOLITO (8080)
│   ├── contacto/
│   │   ├── domain/
│   │   │   ├── model/          Contacto (modelo con sus reglas de negocio)
│   │   │   └── exception/      Excepciones de negocio
│   │   ├── application/
│   │   │   ├── port/in/        Casos de uso (lo que se le puede pedir al módulo)
│   │   │   ├── port/out/       Lo que el módulo necesita del exterior
│   │   │   └── service/        Implementación de los casos de uso (sin Spring)
│   │   └── infrastructure/
│   │       ├── web/            Controller REST + DTOs (adaptador de entrada)
│   │       ├── persistence/    Entidad JPA, repositorio, mapper y adaptadores de salida
│   │       └── config/         Registro del servicio como bean de Spring
│   ├── proyecto/            (misma estructura)
│   ├── espacio/             (misma estructura; habla con proyecto por ProyectoDeEspacioPort)
│   ├── usuario/                (misma estructura + infrastructure/security: BCrypt y JWT)
│   ├── interno/                Endpoints /internal para cliente-service
│   ├── copiacliente/           Copia local de los clientes, al día con los eventos de Kafka
│   ├── compartido/             Lo que usan varios módulos: Pagina y excepciones comunes (Java puro)
│   ├── exception/              Traduce las excepciones a respuestas HTTP (GlobalExceptionHandler)
│   └── config/                 Configuración común (OpenAPI, Spring Security y JWT)
│
└── microservicios/cliente-service/                           MICROSERVICIO (8081)
    ├── pom.xml
    └── src/main/java/com/gestioncomercial/cliente/
        ├── ClienteServiceApplication.java
        ├── domain/             Cliente
        ├── application/        Casos de uso, puertos y ClienteService
        └── infrastructure/
            ├── web/            ClienteController + DTOs
            ├── persistence/    Entidad JPA, repositorio, Specifications
            ├── http/           Adaptador que pregunta al monolito y a cita-service (DatosRelacionadosHttpAdapter)
            ├── config/         Beans, Spring Security y clientes HTTP
            └── exception/      Gestión de errores

└── microservicios/cita-service/                         MICROSERVICIO (8082)
    ├── pom.xml
    └── src/main/java/com/gestioncomercial/cita/
        ├── CitaServiceApplication.java
        ├── domain/             Cita, TipoCita
        ├── application/        Casos de uso, puertos y CitaService
        └── infrastructure/
            ├── web/            CitaController + DTOs y endpoint interno tiene-citas
            ├── persistence/    Entidad JPA, repositorio, mapper y la copia local de clientes
            ├── messaging/      Escucha los eventos de clientes (Kafka)
            ├── config/         Beans y Spring Security
            └── exception/      Gestión de errores

└── microservicios/api-gateway/                               API GATEWAY (8000)
    ├── pom.xml                 Spring Cloud Gateway (WebMVC)
    └── src/main/
        ├── java/.../gateway/ApiGatewayApplication.java
        └── resources/application.yml    Las rutas: qué URL va a qué servicio

└── libs/auditoria/                                           LIBRERÍA COMÚN
    ├── pom.xml                 Versión propia (1.0.0), jar no ejecutable
    └── src/main/
        ├── java/.../comun/auditoria/    EntidadAuditada y AuditoriaAutoConfiguration
        └── resources/META-INF/spring/   Registro de la auto-configuración
```

### La arquitectura se comprueba sola

`ArquitecturaTest` (con [ArchUnit](https://www.archunit.org/), en el monolito, `cliente-service` y `cita-service`) falla, y con él el CI, si:

- el núcleo (`domain` y `application`) usa Spring, JPA o algo de `infrastructure`;
- el dominio usa los casos de uso o los puertos;
- un controller se salta los casos de uso y va directo a la base de datos, al service o a un puerto de salida;
- una entidad JPA, un `*UseCase` o un `*Port` no está en su paquete.

### Responsabilidades

| Capa | Pieza | Responsabilidad |
| --- | --- | --- |
| **Dominio** | `Cliente`, `Contacto`, `Proyecto`, `Cita` | Datos y reglas de negocio. Se crean con métodos de fábrica (`nueva()`) que validan, y solo cambian a través de métodos que aplican las reglas (`actualizar()`, `cambiarFase()`, `completar()`) |
| **Aplicación** | Puertos `in` (`CrearClienteUseCase`, `CambiarFaseUseCase`…) | Contratos de entrada: una interfaz por acción de negocio |
| | Puertos `out` (`ClienteRepositoryPort`, `DatosRelacionadosPort`…) | Contratos de salida: lo que el núcleo necesita, sin saber cómo se obtiene |
| | `*Service` | Coordina el dominio y los puertos. No lleva anotaciones de Spring |
| **Infraestructura** | `*Controller` + DTOs | Traduce HTTP/JSON ⇄ casos de uso |
| | `*Entity`, `*JpaRepository`, `*Mapper` | Representación en tablas y conversión dominio ⇄ entidad |
| | `*JpaAdapter` y demás adaptadores | Implementan los puertos de salida con Spring Data JPA |
| | `*Config` | Crea cada servicio con sus adaptadores (`@Bean`) |

### Decisiones de diseño

- **Relaciones por identificador en el dominio.** El modelo de dominio guarda solo el `id` de las entidades relacionadas (`clienteId`, `contactoId`). La relación proyecto → contacto usa `@ManyToOne` en la entidad JPA, porque los dos viven en la misma base de datos. Las relaciones con cliente son solo un `Long clienteId`, sin clave foránea, porque los clientes viven en otro servicio.
- **Módulos desacoplados.** Cuando un módulo necesita información de otro, lo pide a través de un puerto propio y mínimo (por ejemplo, `ClienteDeContactoPort.buscarNombre()` o `ContactoResumen` en proyectos), nunca usando directamente el dominio del otro módulo.
- **La API nunca expone el dominio ni las entidades JPA.** Los controladores reciben un `*Request` y devuelven un `*Response`.

---

## Modelo de datos

```
               ┌──────────── * CITA
               │
CLIENTES 1 ────┼──────────── * CONTACTO
               │                   1
               │                   │ (opcional)
               └──── * PROYECTO *
                         1
                         │
                         * ESPACIO
```

- Un **cliente** tiene muchos **contactos**, **proyectos** y **citas**. Los clientes están en `clientedb` y el resto en `gestiondb`: la relación se guarda solo con el `clienteId`.
- Cada **proyecto** pertenece a un cliente y puede tener un **contacto principal**, que debe ser del mismo cliente.
- Cada **proyecto** tiene de 0 a muchos **espacios** (lo que se decora: el salón, un dormitorio, el local entero...). Al borrar el proyecto se borran sus espacios.

En todos los módulos, el `id` lo asigna la base de datos: si el cliente lo incluye en el cuerpo de un `POST` o `PUT`, se ignora.

### Cliente

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `nombre` | `String` | Sí | Nombre del cliente (una persona o una familia) |
| `telefono` | `String` | No | Hasta 20 caracteres |
| `email` | `String` | No | Tiene que tener formato de email |
| `provincia` | `String` | Sí | Provincia donde está la casa |

```json
{ "id": 1, "nombre": "Marta Llano", "telefono": "600555101", "email": "marta@email.com", "provincia": "Valladolid" }
```

### Contacto

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `nombre` | `String` | Sí | Nombre de pila |
| `apellidos` | `String` | No | Apellidos |
| `cargo` | `String` | No | Puesto en el cliente |
| `email` | `String` | No | Debe contener `@` si se indica |
| `telefono` | `String` | No | Teléfono de contacto |
| `clienteId` | `Long` | Sí | Cliente al que pertenece |

La respuesta incluye además `clienteNombre`:

```json
{
  "id": 1, "nombre": "Ana", "apellidos": "López García", "cargo": "Directora de compras",
  "email": "ana@acme.com", "telefono": "600 123 456", "clienteId": 1, "clienteNombre": "Acme S.L."
}
```

### Proyecto

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `titulo` | `String` | Sí | Nombre del proyecto ("Salón de Marta") |
| `presupuesto` | `BigDecimal` | Sí | Presupuesto del proyecto (no negativo, 2 decimales) |
| `fase` | `Fase` | No | Fase del proyecto. Por defecto, `IDEA` |
| `fechaEntrega` | `LocalDate` | No | Formato `AAAA-MM-DD` |
| `clienteId` | `Long` | Sí | Cliente del proyecto |
| `contactoId` | `Long` | No | Contacto principal (del mismo cliente) |

La respuesta incluye además `clienteNombre`, `contactoNombre` y `espacio`: el **primer espacio** del proyecto (tipo y colores, para dibujar su pósit) o `null` si aún no tiene. En los listados se obtienen los primeros espacios de toda la página con una sola consulta:

```json
{
  "id": 1, "titulo": "El salón de Marta", "presupuesto": 12000.50, "fase": "DISENO",
  "fechaEntrega": "2026-12-15", "clienteId": 1, "clienteNombre": "Acme S.L.",
  "contactoId": 1, "contactoNombre": "Ana",
  "espacio": { "tipo": "SALON", "pared": "#c9cdb4", "suelo": "#b98d62", "muebles": "#5f6b45", "detalles": "#d99a6c" }
}
```

#### Fases del proyecto

| Fase | Significado |
| --- | --- |
| `IDEA` | El cliente ha pedido algo y se está pensando |
| `DISENO` | Eligiendo colores y muebles, haciendo presupuesto |
| `COMPRAS` | Pidiendo muebles y materiales |
| `OBRA` | Montaje en la casa |
| `ENTREGADO` | Terminado |
| `CANCELADO` | El cliente no siguió adelante |

### Espacio

Lo que se decora dentro de un proyecto. Un proyecto puede tener uno solo (el salón) o muchos (un piso entero).

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `proyectoId` | `Long` | En la URL | Proyecto al que pertenece |
| `tipo` | `TipoEspacio` | Sí | `SALON`, `DORMITORIO`, `COCINA`, `BANO`, `COMEDOR`, `DESPACHO`, `TERRAZA`, `LOCAL` u `OTRO` |
| `nombre` | `String` | No | Por ejemplo, "Dormitorio de los niños" |
| `pared`, `suelo`, `muebles`, `detalles` | `String` | No | Colores con formato `#a1b2c3`: los 4 o ninguno. Sin ellos se ponen unos por defecto; al actualizar, se conservan los que tenía |

```json
{
  "id": 3, "proyectoId": 1, "tipo": "DORMITORIO", "nombre": "Dormitorio de los niños",
  "pared": "#dce9f2", "suelo": "#a87b55", "muebles": "#3f5468", "detalles": "#e9c27a"
}
```

Un color mal escrito responde `400` con el error en su campo: `{ "errores": { "suelo": "El color tiene que tener el formato #a1b2c3" } }`.

### Cita

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `tipo` | `TipoCita` | Sí | `VISITA` (en casa del cliente), `REUNION` (en el estudio), `LLAMADA` o `ENTREGA` (montaje o recogida) |
| `asunto` | `String` | Sí | Descripción breve |
| `descripcion` | `String` | No | Detalle de la cita |
| `fecha` | `LocalDateTime` | Sí | Formato `AAAA-MM-DDTHH:MM:SS` |
| `completada` | `boolean` | Automático | Siempre empieza en `false`; cambia con `PATCH …/completar` |
| `clienteId` | `Long` | Sí | Cliente con la que se realiza |

```json
{
  "id": 1, "tipo": "VISITA", "asunto": "Tomar medidas del salón", "descripcion": null,
  "fecha": "2026-11-20T10:00:00", "completada": false, "clienteId": 1
}
```

Una cita está **vencida** si no está completada y su fecha ya ha pasado.

---

## API REST

La documentación completa e interactiva está disponible en [Swagger UI](#documentación-interactiva-swagger).

Todos los endpoints se usan a través del **API Gateway**: `http://localhost:8000`. Las tablas indican en qué servicio vive cada uno, pero el cliente no necesita saberlo.

### Paginación

Los listados generales (`/api/clientes`, `/api/clientes/buscar`, `/api/contactos` y `/api/proyectos`) devuelven **una página** de resultados, no todos. Admiten tres parámetros opcionales:

| Parámetro | Por defecto | Significado |
| --- | --- | --- |
| `page` | `0` | Número de página (la primera es la 0) |
| `size` | `20` | Elementos por página (entre 1 y 100) |
| `sort` | `nombre` (`id` en proyectos) | Campo por el que se ordena |

```json
GET /api/contactos?page=1&size=2&sort=apellidos

{
  "contenido": [ { "id": 4, "nombre": "Elena", ... }, { "id": 2, "nombre": "Marta", ... } ],
  "pagina": 1,
  "tamano": 2,
  "totalElementos": 5,
  "totalPaginas": 3
}
```

Una página negativa, un tamaño fuera de rango o un campo de orden no permitido responden `400`. La respuesta usa un tipo propio, `Pagina<T>`, y no el `Page` de Spring: el núcleo de la arquitectura hexagonal no depende del framework, y el adaptador JPA traduce un tipo al otro. Los listados de un cliente concreta (`/api/clientes/{id}/contactos`...) no se paginan, porque devuelven pocos elementos.

### Clientes (`cliente-service`, puerto 8081)

Necesitan el mismo token que se obtiene al hacer login en el monolito.

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/clientes` | Listar clientes ([paginado](#paginación)) | `200` |
| `GET` | `/api/clientes/{id}` | Obtener un cliente | `200` |
| `GET` | `/api/clientes/buscar` | Búsqueda con filtros combinables (`nombre`, `provincia`), paginada | `200` |
| `POST` | `/api/clientes` | Registrar un cliente | `201` |
| `POST` | `/api/clientes/lote` | Registrar varias clientes en una única operación | `201` |
| `PUT` | `/api/clientes/{id}` | Actualizar un cliente | `200` |
| `DELETE` | `/api/clientes/{id}` | Eliminar un cliente (sin contactos, proyectos ni citas) | `204` |

### Usuarios (monolito, puerto 8080)

| Método | Endpoint | Quién | Descripción | Respuesta |
| --- | --- | --- | --- | --- |
| `GET` | `/api/usuarios` | ADMIN | Listar usuarios ([paginado](#paginación), sin contraseñas) | `200` |
| `GET` | `/api/usuarios/equipo` | ADMIN y DISENADOR | Email y rol de los usuarios activos, para asignar citas | `200` |
| `PATCH` | `/api/usuarios/{id}/rol` | ADMIN | Cambiar el rol: `{ "rol": "ADMIN" }`. Un ADMIN no puede quitarse a sí mismo el rol (`409`) | `200` |
| `PATCH` | `/api/usuarios/{id}/desactivar` | ADMIN | Quitar el acceso **sin borrar** el usuario. Un ADMIN no puede desactivarse a sí mismo (`409`) | `200` |
| `PATCH` | `/api/usuarios/{id}/activar` | ADMIN | Devolver el acceso | `200` |
| `PATCH` | `/api/usuarios/yo/password` | Cualquiera | Cambiar la propia contraseña: `{ "actual": "...", "nueva": "..." }` | `204` |

Un usuario desactivado no puede hacer login: aunque su contraseña sea correcta, recibe `403`. La columna `activo` se añadió con la migración Flyway `V3`.

### Contactos (monolito, puerto 8080)

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/contactos` | Listar contactos ([paginado](#paginación)) | `200` |
| `GET` | `/api/contactos/{id}` | Obtener un contacto | `200` |
| `GET` | `/api/clientes/{clienteId}/contactos` | Contactos de un cliente | `200` |
| `POST` | `/api/contactos` | Registrar un contacto | `201` |
| `PUT` | `/api/contactos/{id}` | Actualizar un contacto (puede cambiar de cliente) | `200` |
| `DELETE` | `/api/contactos/{id}` | Eliminar un contacto (sin proyectos) | `204` |

### Proyectos (monolito, puerto 8080)

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/proyectos` | Listar proyectos ([paginado](#paginación)); admite `?fase=DISENO` | `200` |
| `GET` | `/api/proyectos/{id}` | Obtener un proyecto | `200` |
| `GET` | `/api/clientes/{clienteId}/proyectos` | Proyectos de un cliente | `200` |
| `POST` | `/api/proyectos` | Registrar un proyecto | `201` |
| `PUT` | `/api/proyectos/{id}` | Actualizar un proyecto | `200` |
| `PATCH` | `/api/proyectos/{id}/fase` | Mover el proyecto a otra fase | `200` |
| `DELETE` | `/api/proyectos/{id}` | Eliminar un proyecto (y sus espacios) | `204` |

### Espacios de un proyecto (monolito, puerto 8080)

Cuelgan de `/api/proyectos/**`, así que el gateway ya los envía al monolito. Si el espacio no es de ese proyecto, responde `404`.

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/proyectos/{proyectoId}/espacios` | Espacios del proyecto, en el orden en que se añadieron | `200` |
| `POST` | `/api/proyectos/{proyectoId}/espacios` | Añadir un espacio | `201` |
| `PUT` | `/api/proyectos/{proyectoId}/espacios/{espacioId}` | Cambiar tipo, nombre o colores | `200` |
| `DELETE` | `/api/proyectos/{proyectoId}/espacios/{espacioId}` | Quitar un espacio (solo ADMIN, como todos los `DELETE`) | `204` |

### Citas (`cita-service`, puerto 8082)

Necesitan el mismo token que se obtiene al hacer login en el monolito.

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/citas?desde=2027-01-04&hasta=2027-01-10` | Agenda: citas entre dos fechas, los dos días incluidos | `200` |
| `GET` | `/api/citas/{id}` | Obtener una cita | `200` |
| `GET` | `/api/citas/vencidas` | Citas pendientes cuya fecha ya ha pasado | `200` |
| `GET` | `/api/clientes/{clienteId}/citas` | Citas de un cliente | `200` |
| `POST` | `/api/citas` | Registrar una cita | `201` |
| `PUT` | `/api/citas/{id}` | Modificar una cita | `200` |
| `PATCH` | `/api/citas/{id}/completar` | Marcar la cita como completada | `200` |
| `DELETE` | `/api/citas/{id}` | Eliminar una cita | `204` |

### Internos (solo para otros servicios)

Los usa `cliente-service` antes de borrar un cliente, llamando **directamente** a cada servicio. Solo admiten `GET`, no piden token y responden `true` o `false`. **No pasan por el gateway**: por el 8000 responden `404`.

| Servicio | Método | Endpoint | Respuesta |
| --- | --- | --- | --- |
| Monolito (8080) | `GET` | `/internal/clientes/{id}/tiene-contactos` | `200` + `true` / `false` |
| Monolito (8080) | `GET` | `/internal/clientes/{id}/tiene-proyectos` | `200` + `true` / `false` |
| `cita-service` (8082) | `GET` | `/internal/clientes/{id}/tiene-citas` | `200` + `true` / `false` |

### Ejemplos de uso

Todos van al gateway (`localhost:8000`). Los ejemplos omiten la cabecera del token para que se lean mejor. En todos hay que añadir `-H "Authorization: Bearer <token>"`.

**Registrar clientes en lote**

```bash
curl -X POST http://localhost:8000/api/clientes/lote \
  -H "Content-Type: application/json" \
  -d '[
        {"nombre":"Marta Llano","telefono":"600555101","provincia":"Valladolid"},
        {"nombre":"Familia Ortega","email":"ortega@email.com","provincia":"Sevilla"}
      ]'
```

> Todos los registros del lote se validan antes de persistirse: si alguno no es válido, no se guarda ninguno.

**Búsqueda de clientes con filtros combinables**

Todos los parámetros son opcionales y se combinan entre sí (condición `AND`). El filtro `nombre` busca coincidencias parciales sin distinguir mayúsculas.

```bash
curl "http://localhost:8000/api/clientes/buscar?provincia=Valladolid&nombre=marta"
```

**Registrar un contacto**

```bash
curl -X POST http://localhost:8000/api/contactos \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"López García","cargo":"Directora de compras","email":"ana@acme.com","clienteId":1}'
```

**Registrar un proyecto y moverlo de fase**

```bash
curl -X POST http://localhost:8000/api/proyectos \
  -H "Content-Type: application/json" \
  -d '{"titulo":"El salón de Marta","presupuesto":12000.50,"fechaEntrega":"2026-12-15","clienteId":1,"contactoId":1}'

curl -X PATCH http://localhost:8000/api/proyectos/1/fase \
  -H "Content-Type: application/json" \
  -d '{"fase":"OBRA"}'
```

**Registrar y completar una cita**

```bash
curl -X POST http://localhost:8000/api/citas \
  -H "Content-Type: application/json" \
  -d '{"tipo":"VISITA","asunto":"Tomar medidas del salón","fecha":"2026-11-20T10:00:00","clienteId":1}'

curl -X PATCH http://localhost:8000/api/citas/1/completar
```

**Consultas relacionadas**

```bash
curl http://localhost:8000/api/clientes/1/contactos
curl http://localhost:8000/api/clientes/1/proyectos
curl http://localhost:8000/api/clientes/1/citas
curl "http://localhost:8000/api/proyectos?fase=DISENO"
curl http://localhost:8000/api/citas/vencidas
```

---

## Reglas de validación y errores

Las reglas de negocio se aplican en el **modelo de dominio** y en los **servicios de aplicación**. Las excepciones se traducen a códigos HTTP en `GlobalExceptionHandler` (`@RestControllerAdvice`). Cada servicio tiene el suyo, y todos responden con el mismo formato.

### Clientes (`cliente-service`)

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre` o `provincia` nulos o vacíos | `400` | `El nombre del cliente es obligatorio` / `La provincia del cliente es obligatoria` |
| `email` sin formato de email | `400` | `El email no tiene un formato válido` |
| Lote nulo o vacío | `400` | `La lista de clientes no puede estar vacía` |
| Identificador inexistente | `404` | `Cliente no encontrado con id {id}` |
| Borrar un cliente con contactos | `409` | `No se puede borrar el cliente {id} porque tiene contactos` |
| Borrar un cliente con proyectos | `409` | `No se puede borrar el cliente {id} porque tiene proyectos` |
| Borrar un cliente con citas | `409` | `No se puede borrar el cliente {id} porque tiene citas` |
| Borrar un cliente con el monolito caído | `500` | No se borra: no se puede comprobar si tiene datos relacionados |

### Contactos

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre` nulo o vacío | `400` | `El nombre del contacto es obligatorio` |
| `clienteId` nulo | `400` | `El cliente del contacto es obligatorio` |
| `email` sin `@` | `400` | `El email del contacto no es válido` |
| Contacto inexistente | `404` | `Contacto no encontrado con id {id}` |
| Cliente inexistente | `404` | `Cliente no encontrado con id {id}` |
| Borrar un contacto con proyectos | `409` | `No se puede borrar el contacto {id} porque tiene proyectos` |
| `cliente-service` caído (en contactos y proyectos) | `500` | No se puede comprobar el cliente |

### Proyectos

| Condición | Código | Mensaje |
| --- | --- | --- |
| `titulo` nulo o vacío | `400` | `El título del proyecto es obligatorio` |
| `presupuesto` nulo | `400` | `El presupuesto del proyecto es obligatorio` |
| `presupuesto` negativo | `400` | `El presupuesto no puede ser negativo` |
| `clienteId` nulo | `400` | `El cliente del proyecto es obligatorio` |
| Contacto de otro cliente | `400` | `El contacto {id} no pertenece al cliente {id}` |
| `fase` nula en el `PATCH` | `400` | `La fase es obligatoria` |
| Proyecto, cliente o contacto inexistentes | `404` | `… no encontrad… con id {id}` |

### Citas (`cita-service`)

| Condición | Código | Mensaje |
| --- | --- | --- |
| `tipo` nulo | `400` | `El tipo de la cita es obligatorio` |
| `asunto` nulo o vacío | `400` | `El asunto de la cita es obligatorio` |
| `fecha` nula | `400` | `La fecha de la cita es obligatoria` |
| `clienteId` nulo | `400` | `El cliente de la cita es obligatorio` |
| Cliente inexistente | `400` | `El cliente {id} no existe` |
| Cita inexistente | `404` | `Cita no encontrada con id {id}` |
| Completar una cita ya completada | `409` | `La cita {id} ya está completada` |
| `cliente-service` caído | `500` | No se puede comprobar el cliente |

### Autenticación

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Público | Devuelve un token JWT (15 minutos) y un `refreshToken` (7 días), junto con el email y el rol |
| `POST` | `/api/auth/refresh` | Público | `{ "refreshToken": "..." }` → token y `refreshToken` nuevos, sin contraseña. Cada `refreshToken` sirve una sola vez (`401` si se reutiliza o ha caducado) |
| `POST` | `/api/auth/logout` | Público | `{ "refreshToken": "..." }` → cierra la sesión (`204`) |
| `POST` | `/api/auth/registro` | `ADMIN` | Crea un usuario (`email`, `password` de 8 caracteres o más y `rol` opcional) |

### Formato de error

Todas las respuestas de error gestionadas comparten el mismo formato:

```json
{
  "status": 409,
  "mensaje": "No se puede borrar el cliente 1 porque tiene contactos",
  "fecha": "2026-10-29T10:15:30"
}
```

Como red de seguridad, cualquier operación que la base de datos rechace por integridad referencial también se devuelve como `409`.

---

## Pruebas

El proyecto cuenta con **258 tests automatizados**: 104 en el monolito, 40 en `cliente-service`, 30 en `cita-service`, 21 en `api-gateway`, 3 en la librería de auditoría y 60 en el frontend.

En Windows, `.\probar.ps1` los pasa todos y termina con un resumen; `.\probar.ps1 cita-service` pasa solo los de ese proyecto. Cada test está en el mismo paquete que la clase que prueba.

| Tipo | Clases | Qué comprueban |
| --- | --- | --- |
| **Unitarios** (JUnit 5 + Mockito) | `ContactoServiceTest`, `ProyectoServiceTest`, `UsuarioServiceTest`, `ClienteServiceTest` y `ClientePaginacionTest` (en `cliente-service`) y `CitaServiceTest` (en `cita-service`) | Reglas de negocio de cada servicio, aislado de la base de datos: los **puertos de salida** se sustituyen por mocks |
| **Integración** (MockMvc) | `ContactoControllerIntegrationTest`, `ProyectoControllerIntegrationTest`, `AuthControllerIntegrationTest`, `RelacionesClienteControllerIntegrationTest`, `ClienteIntegrationTest` (en `cliente-service`) y `CitaControllerIntegrationTest` (en `cita-service`) | La cadena completa con peticiones HTTP reales: controller → caso de uso → servicio → adaptador JPA → base de datos. Las llamadas a `cliente-service` se simulan con `@MockitoBean`; los endpoints `/internal` se prueban sin token |
| **Seguridad** | `SeguridadIntegrationTest` | Con tokens reales: sin token → 401, token falso → 401, `DISENADOR` no puede borrar un proyecto ni crear usuarios → 403, `ADMIN` sí; formato de los errores de seguridad y `/actuator/health` abierto, también las rutas de las probes de Kubernetes (`/liveness` y `/readiness`) |
| **Rutas del gateway** | `GatewayRutasTest` (en `api-gateway`) | Con tres servidores falsos: a qué servicio va cada URL (incluidas las de `/api/clientes/{id}/...` que no son de `cliente-service`), que `/internal` da `404`, que `/docs/...` llega al `/v3/api-docs` de cada servicio y que un servicio que no contesta da `504` |
| **Eventos (Kafka)** | `EventosClienteKafkaAdapterTest` (en `cliente-service`) y `ClienteEventoListenerTest` (en el monolito y en `cita-service`) | Con un **Kafka real** (Testcontainers): que los eventos llegan al topic `clientes` con la clave y el JSON esperados, en orden, y que el topic está compactado. En los consumidores: que cada evento crea, actualiza o borra el cliente en su copia local, también si llega repetido |
| **Auditoría** | `AuditoriaTest` (en `libs/auditoria`) | Con una aplicación mínima de prueba y PostgreSQL real: al crear se guarda el usuario, al modificar otro usuario cambia `modificado_por` pero no `creado_por`, y sin usuario se guarda `sistema`. También comprueba que la auto-configuración se carga sola |

Los tests de integración usan un **PostgreSQL de verdad** (la misma imagen `postgres:17` que Docker Compose) gracias a **Testcontainers**: al empezar, arranca un contenedor vacío, Flyway ejecuta las migraciones sobre él y, al terminar, el contenedor se borra. Así los tests comprueban también que las migraciones SQL funcionan y coinciden con las entidades. Cada test deshace sus cambios al terminar (`@Transactional`).

| Servicio | Cómo se conecta al contenedor |
| --- | --- |
| `cliente-service` | `@Testcontainers` + `@Container @ServiceConnection PostgreSQLContainer` en la clase de test |
| Monolito y `cita-service` | URL especial en `src/test/resources/application.properties`: `jdbc:tc:postgresql:17:///...`. Todas las clases de test comparten un mismo contenedor sin tocar su código |

> **Docker es necesario para los tests.** En GitHub Actions ya está disponible. En Windows con Docker dentro de WSL, Testcontainers necesita llegar al Docker de WSL: Docker escucha también en `tcp://127.0.0.1:2375` (configuración de systemd en WSL) y la variable de entorno de Windows `DOCKER_HOST=tcp://localhost:2375` le indica a Testcontainers dónde está.
 Los tests de negocio simulan un usuario autenticado con `@WithMockUser`; la seguridad se prueba aparte con tokens reales.

### Integración continua (GitHub Actions)

En cada push y pull request a `main` se ejecuta `.github/workflows/ci.yml`:

| Etapa | Qué hace |
| --- | --- |
| **Tests** | Instala la librería de auditoría y ejecuta los tests de los cinco proyectos (los cuatro servicios y la librería), **en paralelo** (una *matrix* con un job por proyecto). Si uno falla, los demás siguen, para ver todos los fallos de una vez |
| **Imágenes Docker** | Si los tests pasan, construye las cuatro imágenes con su `Dockerfile` (en paralelo y con caché). Las que usan la librería se construyen desde la raíz del proyecto, y cada una tiene su `Dockerfile.dockerignore` para enviar a Docker solo su carpeta y `libs/auditoria`. Así un `Dockerfile` roto se detecta en el PR y no al arrancar. Todavía no se publican |
| **Kubernetes** | Despliega toda la aplicación en un clúster kind y la prueba de punta a punta (ver [Kubernetes](#kubernetes)) |

Si se sube otro commit al mismo PR, la ejecución anterior se cancela. La rama `main` está protegida: solo se puede mergear un PR con el CI en verde.

**Dependabot** (`.github/dependabot.yml`) revisa cada lunes si hay versiones nuevas de las dependencias de Maven, de las imágenes base de Docker y de las acciones del CI, y abre un PR con ellas. Las actualizaciones pequeñas llegan agrupadas, y el CI comprueba que todo sigue funcionando antes de mergear.

```bash
# Linux / macOS
./mvnw -f libs/auditoria/pom.xml install                 # librería (antes que los servicios)
./mvnw test                                              # monolito
./mvnw -f microservicios/cliente-service/pom.xml test    # cliente-service
./mvnw -f microservicios/cita-service/pom.xml test  # cita-service
./mvnw -f microservicios/api-gateway/pom.xml test        # api-gateway

# Windows (PowerShell)
.\mvnw.cmd -f libs/auditoria/pom.xml install
.\mvnw.cmd test
.\mvnw.cmd -f microservicios/cliente-service/pom.xml test
.\mvnw.cmd -f microservicios/cita-service/pom.xml test
.\mvnw.cmd -f microservicios/api-gateway/pom.xml test
```

Además, los endpoints se han verificado manualmente con **Postman** y **Swagger UI**.

---

## Hoja de ruta

| Fase | Funcionalidad | Estado |
| --- | --- | --- |
| 1 | Gestión de clientes (CRUD, filtros, alta en lote) | Completado |
| 1 | Filtros dinámicos combinables con JPA Specifications | Completado |
| 1 | DTOs de entrada y salida | Completado |
| 1 | Gestión centralizada de errores con respuestas 400 / 404 / 409 | Completado |
| 2 | Gestión de **contactos** asociados a cada cliente | Completado |
| 2 | Gestión de **proyectos** y sus fases | Completado |
| 2 | Registro de **citas** (visitas, reuniones, llamadas y entregas) | Completado |
| 2 | Documentación interactiva de la API (OpenAPI / Swagger) | Completado |
| 4 | Swagger de los tres servicios en una sola página, a través del gateway | Completado |
| 4 | **Kafka**: eventos de clientes y copias locales en el monolito y en `cita-service` (ya no dependen de `cliente-service` por HTTP) | Completado |
| 4 | **Gestión de usuarios**: listar, cambiar rol, activar y desactivar (ADMIN) y cambiar la propia contraseña | Completado |
| 4 | **Refresh tokens**: tokens de corta duración que se renuevan sin contraseña, sesiones de un solo uso y logout | Completado |
| 2 | Tests unitarios (JUnit + Mockito) y de integración (MockMvc) | Completado |
| 2 | Migración a **arquitectura hexagonal** | Completado |
| 3 | Base de datos **PostgreSQL** con **Docker Compose** | Completado |
| 3 | **Usuarios, autenticación y roles** (Spring Security + JWT) | Completado |
| 3 | Integración continua con **GitHub Actions** | Completado |
| 4 | CI en paralelo, construcción de imágenes Docker, **Dependabot**, `main` protegida y scripts de arranque | Completado |
| 3 | Paginación y ordenación de resultados (tipo propio `Pagina<T>`) | Completado |
| 4 | Migraciones con **Flyway** y tests con **Testcontainers** (PostgreSQL real en lugar de H2) | Completado |
| 4 | **Microservicio de clientes** (`cliente-service`, base de datos propia, comunicación HTTP y JWT compartido) | Completado |
| 4 | `cliente-service` en Docker Compose y en GitHub Actions | Completado |
| 4 | **Microservicio de citas** (`cita-service`, base de datos propia, en Docker Compose y en GitHub Actions) | Completado |
| 4 | **API Gateway** (Spring Cloud Gateway): una sola entrada para todos los servicios, en Docker Compose y en GitHub Actions | Completado |
| 4 | Perfiles `dev` / `prod` en los microservicios, healthchecks y solo el gateway expuesto en Docker | Completado |
| 4 | Validación de los datos de entrada con `@Valid` (400 con todos los errores a la vez) | Completado |
| 4 | **Auditoría** (quién y cuándo creó o modificó cada fila) en una librería común con auto-configuración | Completado |
| 4 | **Kubernetes**: manifiestos de toda la aplicación, probados en el CI con kind | Completado |
| 5 | **Frontend en Angular**: login, clientes, tablero de proyectos por fases con arrastrar y soltar, fichas de proyecto y de cliente | Completado |
| 5 | **Espacios** de cada proyecto con sus colores y un dibujo por tipo | Completado |
| 5 | Panel de métricas del estudio e informes | Pendiente |

---

## Limitaciones conocidas

- Un token (JWT) ya emitido no se puede anular: sigue valiendo hasta que caduca, como mucho 15 minutos (por ejemplo, después de desactivar a un usuario). Lo que sí se anula es la sesión (el *refresh token*).
- Contactos, proyectos y citas guardan el cliente solo por su identificador (sin clave foránea, porque los clientes están en otra base de datos). La existencia del cliente se comprueba en la aplicación, preguntando a `cliente-service`.
- Si `cliente-service` está caído, los contactos, los proyectos y las citas siguen funcionando con su copia local; solo fallan las operaciones sobre las propias clientes. Si el monolito o `cita-service` están caídos, no se pueden borrar clientes (esa comprobación sigue siendo por HTTP, porque necesita la respuesta en el momento).
- Si Kafka está caído al guardar un cliente, el evento se pierde y la copia del monolito no se entera (pendiente: patrón Outbox).
- Los endpoints `/internal/**` no piden token. En Docker están protegidos por la red (sus puertos no se publican y el gateway no los expone), pero un servicio comprometido dentro de esa red podría llamarlos; la mejora sería un token propio de servicio.
