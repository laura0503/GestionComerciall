# Gestión Comercial — CRM

![CI](https://github.com/laura0503/GestionComerciall/actions/workflows/ci.yml/badge.svg)

Backend de un **CRM (Customer Relationship Management)** desarrollado con **Spring Boot** y **arquitectura hexagonal**, orientado a la gestión de la cartera comercial de una empresa: clientes y potenciales clientes, sus personas de contacto, las oportunidades de venta abiertas con cada uno y las actividades comerciales (llamadas, reuniones, correos y tareas).

La versión actual implementa cuatro módulos de negocio relacionados entre sí (**Empresas**, **Contactos**, **Oportunidades de venta** y **Actividades**) y un módulo de **Usuarios** que protege la API con **Spring Security y JWT**.

El proyecto está en plena **migración a microservicios**: **Empresas** (`empresa-service`, puerto 8081) y **Actividades** (`actividad-service`, puerto 8082) ya son servicios independientes, cada uno con su propia base de datos. Usuarios, contactos y oportunidades siguen en el monolito (puerto 8080). Delante de todos hay un **API Gateway** (puerto 8000), la única puerta de entrada para el cliente. Ver [Microservicios](#microservicios).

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

PostgreSQL crea las tres bases de datos solo, la primera vez que arranca: `gestiondb` (por `POSTGRES_DB`), `empresadb` y `actividaddb` (con los scripts `docker/init-empresadb.sql` y `docker/init-actividaddb.sql`).

> **Si tu volumen `pgdata` es anterior a los microservicios**, los scripts no se ejecutan (PostgreSQL solo los lanza con el volumen vacío). En ese caso, crea a mano una vez la base de datos que falte:
>
> ```bash
> docker exec gestionComercial sh -c 'psql -U "$POSTGRES_USER" -d gestiondb -c "CREATE DATABASE empresadb;"'
> docker exec gestionComercial sh -c 'psql -U "$POSTGRES_USER" -d gestiondb -c "CREATE DATABASE actividaddb;"'
> ```

**3. Instalar la librería de auditoría** (los servicios la usan como dependencia; solo hace falta repetirlo si cambia `libs/auditoria`). `.\arrancar.ps1 -SoloBD` ya lo hace:

```bash
./mvnw -f libs/auditoria/pom.xml install -Dmaven.test.skip=true      # Linux / macOS
.\mvnw.cmd -f libs/auditoria/pom.xml install "-Dmaven.test.skip=true"  # Windows (PowerShell)
```

**4. Arrancar los servicios**, cada uno en su terminal (primero `empresa-service`, porque los demás le preguntan por las empresas, y el gateway el último):

```bash
# Linux / macOS
./mvnw -f microservicios/empresa-service/pom.xml spring-boot:run     # empresa-service (8081)
./mvnw spring-boot:run                                                # monolito (8080)
./mvnw -f microservicios/actividad-service/pom.xml spring-boot:run   # actividad-service (8082)
./mvnw -f microservicios/api-gateway/pom.xml spring-boot:run         # api-gateway (8000)

# Windows (PowerShell)
.\mvnw.cmd -f microservicios/empresa-service/pom.xml spring-boot:run
.\mvnw.cmd spring-boot:run
.\mvnw.cmd -f microservicios/actividad-service/pom.xml spring-boot:run
.\mvnw.cmd -f microservicios/api-gateway/pom.xml spring-boot:run
```

| Servicio | URL | Qué contiene |
| --- | --- | --- |
| **`api-gateway`** | **`http://localhost:8000`** | **La entrada para el cliente**: reenvía cada petición al servicio que toca |
| Monolito | `http://localhost:8080` | Usuarios (login), contactos y oportunidades |
| `empresa-service` | `http://localhost:8081` | Empresas |
| `actividad-service` | `http://localhost:8082` | Actividades |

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

Este comando arranca **siete contenedores**: PostgreSQL, **Kafka**, **Kafka UI**, el monolito, `empresa-service`, `actividad-service` y `api-gateway`. Cada contenedor tiene un **healthcheck**: Docker pregunta cada 10 segundos a su `/actuator/health` si está listo, y los servicios arrancan **en orden**, cuando de los que dependen ya están listos de verdad (PostgreSQL → `empresa-service` → monolito y `actividad-service` → `api-gateway`). Con `docker compose --profile app up -d --wait`, el comando no termina hasta que los cinco están `healthy`. Sin `--profile app`, `docker compose up -d` arranca solo PostgreSQL, Kafka y Kafka UI, para desarrollar ejecutando los servicios con Maven o desde el IDE.

**Solo el gateway está abierto.** En Docker, los únicos puertos accesibles desde fuera son el `8000` (`api-gateway`), el `5433` (PostgreSQL), el `9092` (Kafka) y el `8090` (Kafka UI). El monolito, `empresa-service` y `actividad-service` no publican su puerto: solo se llega a ellos desde dentro de la red de Docker, así que nadie puede saltarse el gateway ni llamar a los `/internal/**` desde fuera.

> **En Windows con Docker dentro de WSL:** si no hay ninguna terminal de Ubuntu abierta, Windows puede apagar WSL a los pocos minutos y con él todos los contenedores (salen como `Exited (143)` o `(255)`). `arrancar.ps1` lo evita dejando un proceso oculto que mantiene WSL despierto; `parar.ps1` lo cierra. Si arrancas sin el script, mantén una terminal de Ubuntu abierta.

Dentro de Docker, los servicios se encuentran **por su nombre**, no por `localhost` (dentro de un contenedor, `localhost` es el propio contenedor). Por eso `docker-compose.yml` cambia las direcciones con variables de entorno:

| Contenedor | Variable | Valor en Docker | Valor en local (`application.properties`) |
| --- | --- | --- | --- |
| `app` (monolito) | `EMPRESASERVICE_URL` | `http://empresa-service:8081` | `http://localhost:8081` |
| `empresa-service` | `GESTIONCOMERCIAL_URL` | `http://app:8080` | `http://localhost:8080` |
| `empresa-service` | `ACTIVIDADSERVICE_URL` | `http://actividad-service:8082` | `http://localhost:8082` |
| `actividad-service` | `EMPRESASERVICE_URL` | `http://empresa-service:8081` | `http://localhost:8081` |
| `api-gateway` | `GESTIONCOMERCIAL_URL`, `EMPRESASERVICE_URL`, `ACTIVIDADSERVICE_URL` | `http://app:8080`, `http://empresa-service:8081`, `http://actividad-service:8082` | `http://localhost:8080`, `8081`, `8082` |

Spring convierte cada variable en su propiedad (quita los guiones, cambia los puntos por `_` y pasa todo a mayúsculas): `EMPRESASERVICE_URL` sustituye a `empresa-service.url`.

Para parar los servicios sin parar PostgreSQL: `docker compose --profile app stop api-gateway app empresa-service actividad-service`.

### Documentación interactiva (Swagger)

Con la aplicación arrancada, la documentación de **los tres servicios** está en una sola página:

- **Swagger UI:** `http://localhost:8000/swagger-ui.html`

Arriba a la derecha, el desplegable **Select a definition** cambia de servicio:

| Definición | Especificación OpenAPI (JSON) | La genera |
| --- | --- | --- |
| Monolito (login, contactos, oportunidades) | `http://localhost:8000/v3/api-docs` | El monolito |
| `empresa-service` | `http://localhost:8000/docs/empresa-service` | `empresa-service` (`/v3/api-docs`), a través del gateway |
| `actividad-service` | `http://localhost:8000/docs/actividad-service` | `actividad-service` (`/v3/api-docs`), a través del gateway |

Cómo está montado:

- Cada microservicio publica **solo el JSON** de su documentación (`springdoc-openapi-starter-webmvc-api`, sin página). La página de Swagger la sirve el monolito y lee los tres JSON (`springdoc.swagger-ui.urls`).
- El gateway reenvía `/docs/empresa-service` y `/docs/actividad-service` al `/v3/api-docs` de cada servicio (filtro `SetPath`).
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

El monolito, `empresa-service` y `actividad-service` funcionan igual: un `application.properties` común y un `application-dev.properties` solo con lo que cambia en desarrollo.

Desde Swagger UI se pueden probar las peticiones directamente desde el navegador. Como la API está protegida, primero hay que obtener un token (ver [Seguridad](#seguridad)) y pegarlo en el botón **Authorize**.

### Base de datos

La aplicación usa **PostgreSQL 17** en un contenedor Docker definido en `docker-compose.yml`. Spring Boot lee las credenciales del mismo archivo `.env` que usa Docker (`spring.config.import`), así que se configuran en un único sitio.

| Parámetro | Valor |
| --- | --- |
| Host y puerto | `localhost:5433` (se usa el 5433 para no chocar con un PostgreSQL instalado localmente en el 5432) |
| Bases de datos | `gestiondb` (monolito), `empresadb` (`empresa-service`) y `actividaddb` (`actividad-service`), en el mismo PostgreSQL |
| Usuario / contraseña | Los definidos en `.env` (`DB_USER`, `DB_PASSWORD`) |

Cada servicio usa **solo su propia base de datos**: ninguno lee la base de datos de otro. Cuando necesitan datos de otro servicio, los piden por HTTP. Las tablas `empresas` y `actividades` que quedaron en `gestiondb` tras la migración se eliminaron (antes se guardó una copia con `pg_dump`).

Los datos se guardan en el volumen de Docker `pgdata`, de modo que **se conservan aunque se borre el contenedor**.

#### Migraciones con Flyway

Las tablas **no las crea Hibernate**: cada servicio tiene sus scripts SQL versionados en `src/main/resources/db/migration` (`V1__...sql`, `V2__...sql`...). Al arrancar, **Flyway** ejecuta en orden los que todavía no se han aplicado y los apunta en la tabla `flyway_schema_history` de esa base de datos. Hibernate queda en `ddl-auto=validate`: solo comprueba que las tablas coinciden con las entidades y, si no coinciden, la aplicación no arranca.

| Servicio | Base de datos | Migraciones |
| --- | --- | --- |
| Monolito | `gestiondb` | `V1`: `usuarios`, `contacto` y `oportunidad` (con la clave foránea `oportunidad → contacto`) · `V2`: `copia_empresas` · `V3`: columna `activo` en `usuarios` · `V4`: `refresh_tokens` · `V5`: auditoría en `contacto` y `oportunidad` |
| `empresa-service` | `empresadb` | `V1`: `empresas` · `V2`: auditoría en `empresas` |
| `actividad-service` | `actividaddb` | `V1`: `actividades` · `V2`: `copia_empresas` · `V3`: auditoría en `actividades` |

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

| Acción | Sin token | `COMERCIAL` | `ADMIN` |
| --- | --- | --- | --- |
| `POST /api/auth/login` | ✅ | ✅ | ✅ |
| Swagger UI y `/v3/api-docs` | ✅ | ✅ | ✅ |
| `GET /internal/**` (solo entre servicios; desde el gateway, `404`) | ✅ | ✅ | ✅ |
| Consultar, crear y modificar datos | 401 | ✅ | ✅ |
| Borrar cualquier recurso (`DELETE`) | 401 | 403 | ✅ |
| Crear usuarios (`POST /api/auth/registro`) | 401 | 403 | ✅ |
| Gestionar usuarios (`/api/usuarios`: listar, cambiar rol, activar y desactivar) | 401 | 403 | ✅ |
| Cambiar la propia contraseña (`PATCH /api/usuarios/yo/password`) | 401 | ✅ | ✅ |

El primer `ADMIN` se crea automáticamente al arrancar con los datos de `ADMIN_EMAIL` y `ADMIN_PASSWORD`. A partir de ahí, solo un administrador puede dar de alta usuarios nuevos; si no se indica rol, el usuario se crea como `COMERCIAL`.

Estas reglas son **las mismas en los tres servicios**. El login solo existe en el monolito, pero el token que devuelve sirve también para `empresa-service` y `actividad-service`.

### Detalles de implementación

- **Contraseñas cifradas con BCrypt.** Nunca se guardan ni se devuelven en texto plano.
- **Tokens JWT firmados con HS256** usando `JWT_SECRETO`. Contienen el email (`sub`), el rol (`rol`) y la fecha de caducidad (15 minutos por defecto). El servidor no guarda sesiones (*stateless*): cada petición se valida por su firma.
- **Errores de seguridad con el formato común.** Los 401 y 403 que genera Spring Security antes de llegar a los controladores se devuelven con el mismo JSON que el resto de errores (`RespuestaErrorSeguridad`).
- **Clave y algoritmo en un solo sitio** (`config/JwtConfig`): el mismo `SecretKey` se usa para firmar y para validar los tokens.
- **Mismo mensaje para email inexistente y contraseña incorrecta** (`401 Email o contraseña incorrectos`), para no revelar qué emails están registrados.
- **Encaje en la arquitectura hexagonal:** el módulo `usuario` define los puertos `CifradorPasswordPort` y `GeneradorTokenPort`, implementados en infraestructura por `BCryptCifradorAdapter` y `JwtGeneradorTokenAdapter`. Las reglas de acceso viven en `config/SecurityConfig`, de modo que los controladores de negocio no cambian.
- **Seguridad compartida con `empresa-service`.** El monolito **firma** los tokens; `empresa-service` solo los **comprueba**, con la misma clave (`JWT_SECRETO`) y el mismo algoritmo. Cuando el monolito llama a `empresa-service`, **reenvía el token** de la persona que hizo la petición (*token relay*, en `config/EmpresaServiceClientConfig`).

### Usar el token en Swagger

1. Ejecutar `POST /api/auth/login` con el email y la contraseña.
2. Copiar el valor de `token` de la respuesta.
3. Pulsar **Authorize**, pegar el token y confirmar. Swagger lo enviará en todas las peticiones.

---

## Auditoría

Cada fila de `empresas`, `contacto`, `oportunidad` y `actividades` guarda **quién la creó, quién la modificó por última vez y cuándo**. Los valores los rellena Spring Data JPA al guardar; el usuario es el email del token JWT, o `sistema` si no hay usuario (por ejemplo, al procesar un evento de Kafka).

| Columna | Valor |
| --- | --- |
| `creado_por` / `creado_en` | Quién y cuándo la creó. No cambian nunca (`updatable = false`) |
| `modificado_por` / `modificado_en` | Quién y cuándo la modificó por última vez. Al crearla, coinciden con los de creación |

El código está en una **librería común**, `libs/auditoria`, que usan el monolito, `empresa-service` y `actividad-service` en vez de tener cada uno su copia:

| Pieza | Qué hace |
| --- | --- |
| `EntidadAuditada` | Clase base (`@MappedSuperclass`) con las cuatro columnas. Las entidades la heredan: `ContactoEntity extends EntidadAuditada` |
| `AuditoriaAutoConfiguration` | Activa la auditoría (`@EnableJpaAuditing`) y define quién es el usuario actual. Es una **auto-configuración** registrada en `META-INF/spring/...AutoConfiguration.imports`: basta con añadir la dependencia para que funcione, como un `spring-boot-starter`. Un servicio puede definir su propio `AuditorAware` y sustituir al de la librería (`@ConditionalOnMissingBean`) |

La librería solo contiene código técnico; el dominio de cada servicio no se comparte. Las columnas las crea cada servicio en **su** base de datos con su propia migración de Flyway. La librería tiene versión propia (`1.0.0`) y se instala con `mvn install` antes de compilar los servicios: en local, en cada `Dockerfile` y en el CI.

Las columnas de auditoría no se devuelven en la API; se consultan en la base de datos.

---

## Microservicios

Los módulos de empresas y de actividades se han separado del monolito y son **aplicaciones independientes**, en `microservicios/empresa-service` y `microservicios/actividad-service`, cada una con su propio `pom.xml`, su propia clase `main`, su propio puerto y su propia base de datos.

Contactos y oportunidades siguen juntos en el monolito a propósito: una oportunidad apunta a un contacto (clave foránea), y separarlos obligaría a comprobar esa relación por HTTP en cada operación. Las actividades, en cambio, solo dependen de la empresa, así que eran las más fáciles de sacar.

```
                                 Cliente
                                    │  (solo conoce el 8000)
                                    ▼
                           api-gateway (8000)
                 ┌──────────────────┼──────────────────────┐
                 ▼                  ▼                      ▼
          Monolito (8080)    empresa-service (8081)   actividad-service (8082)
          ├── usuario        └── empresa              └── actividad
          ├── contacto              │                        │
          └── oportunidad       empresadb               actividaddb
                │
            gestiondb

Quién llama           A quién               Para qué
Monolito          ──► empresa-service       ¿existe la empresa?  (reenvía el token)
actividad-service ──► empresa-service       ¿existe la empresa?  (reenvía el token)
empresa-service   ──► Monolito              ¿tiene contactos / oportunidades?  (/internal, sin token)
empresa-service   ──► actividad-service     ¿tiene actividades?                (/internal, sin token)
```

### API Gateway

`microservicios/api-gateway` es una aplicación Spring Boot con **Spring Cloud Gateway (WebMVC)**. No tiene lógica de negocio ni base de datos: mira la URL de cada petición y la reenvía al servicio que corresponde. Las rutas están en su `application.yml`, sin código Java.

El gateway prueba las rutas **en orden** y usa la primera que encaja, así que las más concretas van primero:

| Orden | URL | Servicio |
| --- | --- | --- |
| 1 | `/api/empresas/*/actividades` | `actividad-service` |
| 2 | `/api/empresas/*/contactos`, `/api/empresas/*/oportunidades` | Monolito |
| 3 | `/api/empresas`, `/api/empresas/**` | `empresa-service` |
| 4 | `/api/actividades`, `/api/actividades/**` | `actividad-service` |
| 5 | `/api/auth/**`, `/api/contactos/**`, `/api/oportunidades/**`, Swagger | Monolito |
| 6 | `/docs/empresa-service`, `/docs/actividad-service` | El `/v3/api-docs` de cada microservicio |

- **No toca la seguridad.** Reenvía la cabecera `Authorization` tal cual; cada servicio sigue comprobando el token. El gateway no conoce `JWT_SECRETO`.
- **Esconde los `/internal/**`.** No tienen ruta, así que desde fuera responden `404`. Solo los usan los servicios entre sí, directamente.
- **Tests de rutas.** `GatewayRutasTest` comprueba a qué servicio va cada URL, que `/internal` da `404` y que un servicio que no contesta da `504` (ver [Pruebas](#pruebas)).

### Cómo se comunican

Los servicios se comunican de dos formas: con **eventos de Kafka** cuando solo necesitan enterarse de algo que ha pasado, y por **HTTP** cuando necesitan una respuesta en el momento para decidir algo.

#### Eventos (Kafka)

| Topic | Publica | Eventos | Escucha |
| --- | --- | --- | --- |
| `empresas` (3 particiones, **compactado**) | `empresa-service` | `EmpresaCreada`, `EmpresaActualizada`, `EmpresaBorrada` (clave: el id de la empresa, para que los de una misma empresa lleguen en orden) Monolito (grupo `gestion-comercial`) y `actividad-service` (grupo `actividad-service`): cada uno mantiene su **copia local** de las empresas (tabla `copia_empresas`, id y nombre, en su propia base de datos) |

El monolito y `actividad-service` ya **no preguntan a `empresa-service`** si una empresa existe o cómo se llama: miran su copia. Por eso los contactos, las oportunidades y las actividades **siguen funcionando aunque `empresa-service` esté caído**. Como cada servicio es un **grupo** distinto, los dos reciben todos los eventos, cada uno a su ritmo. A cambio, la copia puede ir unos milisegundos por detrás (*consistencia eventual*).

- **Carga inicial:** `POST /api/empresas/republicar` (solo ADMIN) vuelve a publicar todas las empresas como `EmpresaActualizada`, página a página. Se usó una vez para las empresas creadas antes de Kafka. `actividad-service` ya no la necesitó: al ser un consumidor nuevo, leyó el topic compactado desde el principio y rellenó su copia solo.
- **Topic compactado:** Kafka guarda para siempre el último evento de cada empresa, así que un consumidor nuevo puede reconstruir todas las empresas leyendo el topic desde el principio.
- **Idempotente:** recibir dos veces el mismo evento no cambia nada (`save` por id).
- **Kafka UI** (`http://localhost:8090`) muestra los topics y cada evento.
- **Limitación:** si Kafka está caído justo al guardar una empresa, la empresa se guarda pero su evento se pierde (problema de la «doble escritura»). La solución estándar es el **patrón Outbox**, pendiente.

#### HTTP

| Quién pregunta | Qué necesita | Cómo |
| --- | --- | --- |
| `empresa-service` | Antes de borrar: si la empresa tiene contactos u oportunidades | `GET 8080/internal/empresas/{id}/tiene-contactos` y `tiene-oportunidades` (responden `true` o `false`) |
| `empresa-service` | Antes de borrar: si la empresa tiene actividades | `GET 8082/internal/empresas/{id}/tiene-actividades` |

Las llamadas se hacen con `RestClient` dentro de **adaptadores HTTP** (`infrastructure/http`). Gracias a la arquitectura hexagonal, la migración **solo ha cambiado adaptadores**: los servicios, los puertos y el dominio no se han tocado. Lo mismo pasó al cambiar HTTP por la copia local en el monolito: `ContactoService` y `OportunidadService` siguen usando el mismo puerto (`EmpresaDeContactoPort`, `EmpresaDeOportunidadPort`), y solo se cambió el adaptador HTTP por uno que lee `copia_empresas`.

### Decisiones

- **Una base de datos por servicio.** Entre dos bases de datos no puede haber claves foráneas, así que contactos, oportunidades y actividades guardan solo el `empresaId`. La existencia de la empresa la comprueba la aplicación, preguntando a `empresa-service`.
- **Endpoints internos sin llamada de vuelta.** Los `/internal/**` consultan directamente `existsByEmpresaId`. Si usaran los servicios (por ejemplo, `ContactoService.listarPorEmpresa`), el monolito volvería a preguntar a `empresa-service`, y se formaría un círculo. Lo mismo hace `actividad-service`.
- **Si un servicio está caído, la operación falla (500).** Por ejemplo, si el monolito o `actividad-service` no responden, `empresa-service` **no borra** la empresa: es más seguro no borrar que dejar contactos apuntando a una empresa que ya no existe.
- **Tests sin depender del otro servicio.** Los tests sustituyen los puertos HTTP por mocks (`@MockitoBean`), así que no necesitan otros servicios arrancados.

### Cómo se hizo la migración

Se siguió el **patrón estrangulador** (*strangler fig*): el microservicio fue quitándole trabajo al monolito poco a poco, sin un momento en el que la aplicación dejara de funcionar.

| Paso | Qué se hizo |
| --- | --- |
| 1 | Crear `empresa-service` con su base de datos `empresadb` y copiar las empresas |
| 2 | Contacto, oportunidad y actividad dejan de leer la tabla `empresas` y preguntan por HTTP |
| 3 | Sustituir `@ManyToOne EmpresaEntity` por `Long empresaId` y borrar las claves foráneas en PostgreSQL |
| 4 | `empresa-service` pregunta al monolito antes de borrar una empresa |
| 5 | Proteger `empresa-service` con JWT y borrar el módulo `empresa` del monolito |

Las actividades se migraron igual, ya con todo lo aprendido: `actividad-service` con su base de datos `actividaddb`, la misma seguridad JWT, el endpoint interno `tiene-actividades` trasladado del monolito al microservicio (ahora `empresa-service` pregunta a dos sitios antes de borrar) y, al final, el módulo `actividad` borrado del monolito.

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
    ├── empresa-service.yaml      8081
    ├── actividad-service.yaml    8082
    └── api-gateway.yaml          8000
```

Cada servicio tiene un **Deployment** (qué imagen, cuántas copias, variables y recursos) y un **Service** (un nombre fijo dentro del clúster, como `empresa-service:8081`).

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
3. A través del gateway: hace login como admin, crea una empresa y la consulta.
4. Borra el Pod de `empresa-service`, espera a que Kubernetes cree otro y comprueba que la empresa sigue ahí (los datos están en PostgreSQL, no en el Pod).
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
│   │       ├── http/           Adaptadores que preguntan a empresa-service
│   │       └── config/         Registro del servicio como bean de Spring
│   ├── oportunidad/            (misma estructura)
│   ├── usuario/                (misma estructura + infrastructure/security: BCrypt y JWT)
│   ├── interno/                Endpoints /internal para empresa-service
│   ├── exception/              Gestión común de errores (GlobalExceptionHandler)
│   └── config/                 Configuración común (OpenAPI, Spring Security, JWT y cliente HTTP)
│
└── microservicios/empresa-service/                           MICROSERVICIO (8081)
    ├── pom.xml
    └── src/main/java/com/gestioncomercial/empresa/
        ├── EmpresaServiceApplication.java
        ├── domain/             Empresa
        ├── application/        Casos de uso, puertos y EmpresaService
        └── infrastructure/
            ├── web/            EmpresaController + DTOs
            ├── persistence/    Entidad JPA, repositorio, Specifications
            ├── http/           Adaptador que pregunta al monolito y a actividad-service (DatosRelacionadosHttpAdapter)
            ├── config/         Beans, Spring Security y clientes HTTP
            └── exception/      Gestión de errores

└── microservicios/actividad-service/                         MICROSERVICIO (8082)
    ├── pom.xml
    └── src/main/java/com/gestioncomercial/actividad/
        ├── ActividadServiceApplication.java
        ├── domain/             Actividad, TipoActividad
        ├── application/        Casos de uso, puertos y ActividadService
        └── infrastructure/
            ├── web/            ActividadController + DTOs y endpoint interno tiene-actividades
            ├── persistence/    Entidad JPA, repositorio y mapper
            ├── http/           Adaptador que pregunta a empresa-service (EmpresaConsultaHttpAdapter)
            ├── config/         Beans, Spring Security y cliente HTTP (con reenvío del token)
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

### Responsabilidades

| Capa | Pieza | Responsabilidad |
| --- | --- | --- |
| **Dominio** | `Empresa`, `Contacto`, `Oportunidad`, `Actividad` | Datos y reglas de negocio. Se crean con métodos de fábrica (`nueva()`) que validan, y solo cambian a través de métodos que aplican las reglas (`actualizar()`, `cambiarFase()`, `completar()`) |
| **Aplicación** | Puertos `in` (`CrearEmpresaUseCase`, `CambiarFaseUseCase`…) | Contratos de entrada: una interfaz por acción de negocio |
| | Puertos `out` (`EmpresaRepositoryPort`, `DatosRelacionadosPort`…) | Contratos de salida: lo que el núcleo necesita, sin saber cómo se obtiene |
| | `*Service` | Coordina el dominio y los puertos. No lleva anotaciones de Spring |
| **Infraestructura** | `*Controller` + DTOs | Traduce HTTP/JSON ⇄ casos de uso |
| | `*Entity`, `*JpaRepository`, `*Mapper` | Representación en tablas y conversión dominio ⇄ entidad |
| | `*JpaAdapter` y demás adaptadores | Implementan los puertos de salida con Spring Data JPA |
| | `*Config` | Crea cada servicio con sus adaptadores (`@Bean`) |

### Decisiones de diseño

- **Relaciones por identificador en el dominio.** El modelo de dominio guarda solo el `id` de las entidades relacionadas (`empresaId`, `contactoId`). La relación oportunidad → contacto usa `@ManyToOne` en la entidad JPA, porque los dos viven en la misma base de datos. Las relaciones con empresa son solo un `Long empresaId`, sin clave foránea, porque las empresas viven en otro servicio.
- **Módulos desacoplados.** Cuando un módulo necesita información de otro, lo pide a través de un puerto propio y mínimo (por ejemplo, `EmpresaDeContactoPort.buscarNombre()` o `ContactoResumen` en oportunidades), nunca usando directamente el dominio del otro módulo.
- **La API nunca expone el dominio ni las entidades JPA.** Los controladores reciben un `*Request` y devuelven un `*Response`.

---

## Modelo de datos

```
               ┌──────────── * ACTIVIDAD
               │
EMPRESAS 1 ────┼──────────── * CONTACTO
               │                   1
               │                   │ (opcional)
               └──── * OPORTUNIDAD *
```

- Una **empresa** tiene muchos **contactos**, **oportunidades** y **actividades**. Las empresas están en `empresadb` y el resto en `gestiondb`: la relación se guarda solo con el `empresaId`.
- Cada **oportunidad** pertenece a una empresa y puede tener un **contacto principal**, que debe ser de esa misma empresa.

En todos los módulos, el `id` lo asigna la base de datos: si el cliente lo incluye en el cuerpo de un `POST` o `PUT`, se ignora.

### Empresa

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `nombre` | `String` | Sí | Razón social o nombre comercial |
| `sector` | `String` | Sí | Sector de actividad |
| `provincia` | `String` | Sí | Provincia de la sede |
| `estado` | `String` | Sí | Situación comercial (p. ej. `Cliente`, `Potencial`, `Inactiva`) |

```json
{ "id": 1, "nombre": "Acme S.L.", "sector": "Tecnología", "provincia": "Madrid", "estado": "Cliente" }
```

### Contacto

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `nombre` | `String` | Sí | Nombre de pila |
| `apellidos` | `String` | No | Apellidos |
| `cargo` | `String` | No | Puesto en la empresa |
| `email` | `String` | No | Debe contener `@` si se indica |
| `telefono` | `String` | No | Teléfono de contacto |
| `empresaId` | `Long` | Sí | Empresa a la que pertenece |

La respuesta incluye además `empresaNombre`:

```json
{
  "id": 1, "nombre": "Ana", "apellidos": "López García", "cargo": "Directora de compras",
  "email": "ana@acme.com", "telefono": "600 123 456", "empresaId": 1, "empresaNombre": "Acme S.L."
}
```

### Oportunidad

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `titulo` | `String` | Sí | Descripción breve de la venta |
| `importe` | `BigDecimal` | Sí | Importe estimado (no negativo, 2 decimales) |
| `fase` | `Fase` | No | Fase del embudo. Por defecto, `PROSPECCION` |
| `fechaCierrePrevista` | `LocalDate` | No | Formato `AAAA-MM-DD` |
| `empresaId` | `Long` | Sí | Empresa a la que se vende |
| `contactoId` | `Long` | No | Contacto principal (de la misma empresa) |

La respuesta incluye además `empresaNombre` y `contactoNombre`:

```json
{
  "id": 1, "titulo": "Renovación de 50 licencias", "importe": 12000.50, "fase": "PROPUESTA",
  "fechaCierrePrevista": "2026-12-15", "empresaId": 1, "empresaNombre": "Acme S.L.",
  "contactoId": 1, "contactoNombre": "Ana"
}
```

#### Embudo de ventas

| Fase | Significado |
| --- | --- |
| `PROSPECCION` | Se ha detectado una posible venta |
| `CUALIFICACION` | Hay interés real y presupuesto |
| `PROPUESTA` | Se ha enviado presupuesto |
| `NEGOCIACION` | Ajuste de precio y condiciones |
| `GANADA` | Venta cerrada |
| `PERDIDA` | Venta descartada |

### Actividad

| Campo | Tipo | Obligatorio | Descripción |
| --- | --- | --- | --- |
| `id` | `Long` | Autogenerado | Identificador único |
| `tipo` | `TipoActividad` | Sí | `LLAMADA`, `REUNION`, `EMAIL` o `TAREA` |
| `asunto` | `String` | Sí | Descripción breve |
| `descripcion` | `String` | No | Detalle de la actividad |
| `fecha` | `LocalDateTime` | Sí | Formato `AAAA-MM-DDTHH:MM:SS` |
| `completada` | `boolean` | Automático | Siempre empieza en `false`; cambia con `PATCH …/completar` |
| `empresaId` | `Long` | Sí | Empresa con la que se realiza |

```json
{
  "id": 1, "tipo": "LLAMADA", "asunto": "Llamar para cerrar el presupuesto", "descripcion": null,
  "fecha": "2026-11-20T10:00:00", "completada": false, "empresaId": 1
}
```

Una actividad está **vencida** si no está completada y su fecha ya ha pasado.

---

## API REST

La documentación completa e interactiva está disponible en [Swagger UI](#documentación-interactiva-swagger).

Todos los endpoints se usan a través del **API Gateway**: `http://localhost:8000`. Las tablas indican en qué servicio vive cada uno, pero el cliente no necesita saberlo.

### Paginación

Los listados generales (`/api/empresas`, `/api/empresas/buscar`, `/api/contactos` y `/api/oportunidades`) devuelven **una página** de resultados, no todos. Admiten tres parámetros opcionales:

| Parámetro | Por defecto | Significado |
| --- | --- | --- |
| `page` | `0` | Número de página (la primera es la 0) |
| `size` | `20` | Elementos por página (entre 1 y 100) |
| `sort` | `nombre` (`id` en oportunidades) | Campo por el que se ordena |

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

Una página negativa, un tamaño fuera de rango o un campo de orden no permitido responden `400`. La respuesta usa un tipo propio, `Pagina<T>`, y no el `Page` de Spring: el núcleo de la arquitectura hexagonal no depende del framework, y el adaptador JPA traduce un tipo al otro. Los listados de una empresa concreta (`/api/empresas/{id}/contactos`...) no se paginan, porque devuelven pocos elementos.

### Empresas (`empresa-service`, puerto 8081)

Necesitan el mismo token que se obtiene al hacer login en el monolito.

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/empresas` | Listar empresas ([paginado](#paginación)) | `200` |
| `GET` | `/api/empresas/{id}` | Obtener una empresa | `200` |
| `GET` | `/api/empresas/buscar` | Búsqueda con filtros combinables (`nombre`, `sector`, `provincia`, `estado`), paginada | `200` |
| `POST` | `/api/empresas` | Registrar una empresa | `201` |
| `POST` | `/api/empresas/lote` | Registrar varias empresas en una única operación | `201` |
| `PUT` | `/api/empresas/{id}` | Actualizar una empresa | `200` |
| `DELETE` | `/api/empresas/{id}` | Eliminar una empresa (sin contactos, oportunidades ni actividades) | `204` |

### Usuarios (monolito, puerto 8080)

| Método | Endpoint | Quién | Descripción | Respuesta |
| --- | --- | --- | --- | --- |
| `GET` | `/api/usuarios` | ADMIN | Listar usuarios ([paginado](#paginación), sin contraseñas) | `200` |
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
| `GET` | `/api/empresas/{empresaId}/contactos` | Contactos de una empresa | `200` |
| `POST` | `/api/contactos` | Registrar un contacto | `201` |
| `PUT` | `/api/contactos/{id}` | Actualizar un contacto (puede cambiar de empresa) | `200` |
| `DELETE` | `/api/contactos/{id}` | Eliminar un contacto (sin oportunidades) | `204` |

### Oportunidades (monolito, puerto 8080)

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/oportunidades` | Listar oportunidades ([paginado](#paginación)); admite `?fase=PROPUESTA` | `200` |
| `GET` | `/api/oportunidades/{id}` | Obtener una oportunidad | `200` |
| `GET` | `/api/empresas/{empresaId}/oportunidades` | Oportunidades de una empresa | `200` |
| `POST` | `/api/oportunidades` | Registrar una oportunidad | `201` |
| `PUT` | `/api/oportunidades/{id}` | Actualizar una oportunidad | `200` |
| `PATCH` | `/api/oportunidades/{id}/fase` | Mover la oportunidad a otra fase | `200` |
| `DELETE` | `/api/oportunidades/{id}` | Eliminar una oportunidad | `204` |

### Actividades (`actividad-service`, puerto 8082)

Necesitan el mismo token que se obtiene al hacer login en el monolito.

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/actividades/{id}` | Obtener una actividad | `200` |
| `GET` | `/api/actividades/vencidas` | Actividades pendientes cuya fecha ya ha pasado | `200` |
| `GET` | `/api/empresas/{empresaId}/actividades` | Actividades de una empresa | `200` |
| `POST` | `/api/actividades` | Registrar una actividad | `201` |
| `PATCH` | `/api/actividades/{id}/completar` | Marcar la actividad como completada | `200` |
| `DELETE` | `/api/actividades/{id}` | Eliminar una actividad | `204` |

### Internos (solo para otros servicios)

Los usa `empresa-service` antes de borrar una empresa, llamando **directamente** a cada servicio. Solo admiten `GET`, no piden token y responden `true` o `false`. **No pasan por el gateway**: por el 8000 responden `404`.

| Servicio | Método | Endpoint | Respuesta |
| --- | --- | --- | --- |
| Monolito (8080) | `GET` | `/internal/empresas/{id}/tiene-contactos` | `200` + `true` / `false` |
| Monolito (8080) | `GET` | `/internal/empresas/{id}/tiene-oportunidades` | `200` + `true` / `false` |
| `actividad-service` (8082) | `GET` | `/internal/empresas/{id}/tiene-actividades` | `200` + `true` / `false` |

### Ejemplos de uso

Todos van al gateway (`localhost:8000`). Los ejemplos omiten la cabecera del token para que se lean mejor. En todos hay que añadir `-H "Authorization: Bearer <token>"`.

**Registrar empresas en lote**

```bash
curl -X POST http://localhost:8000/api/empresas/lote \
  -H "Content-Type: application/json" \
  -d '[
        {"nombre":"Acme S.L.","sector":"Tecnología","provincia":"Madrid","estado":"Cliente"},
        {"nombre":"Bar Pepe","sector":"Hostelería","provincia":"Sevilla","estado":"Potencial"}
      ]'
```

> Todos los registros del lote se validan antes de persistirse: si alguno no es válido, no se guarda ninguno.

**Búsqueda de empresas con filtros combinables**

Todos los parámetros son opcionales y se combinan entre sí (condición `AND`). El filtro `nombre` busca coincidencias parciales sin distinguir mayúsculas.

```bash
curl "http://localhost:8000/api/empresas/buscar?provincia=Madrid&sector=Tecnología"
```

**Registrar un contacto**

```bash
curl -X POST http://localhost:8000/api/contactos \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"López García","cargo":"Directora de compras","email":"ana@acme.com","empresaId":1}'
```

**Registrar una oportunidad y avanzarla en el embudo**

```bash
curl -X POST http://localhost:8000/api/oportunidades \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Renovación de 50 licencias","importe":12000.50,"fechaCierrePrevista":"2026-12-15","empresaId":1,"contactoId":1}'

curl -X PATCH http://localhost:8000/api/oportunidades/1/fase \
  -H "Content-Type: application/json" \
  -d '{"fase":"NEGOCIACION"}'
```

**Registrar y completar una actividad**

```bash
curl -X POST http://localhost:8000/api/actividades \
  -H "Content-Type: application/json" \
  -d '{"tipo":"LLAMADA","asunto":"Llamar para cerrar el presupuesto","fecha":"2026-11-20T10:00:00","empresaId":1}'

curl -X PATCH http://localhost:8000/api/actividades/1/completar
```

**Consultas relacionadas**

```bash
curl http://localhost:8000/api/empresas/1/contactos
curl http://localhost:8000/api/empresas/1/oportunidades
curl http://localhost:8000/api/empresas/1/actividades
curl "http://localhost:8000/api/oportunidades?fase=PROPUESTA"
curl http://localhost:8000/api/actividades/vencidas
```

---

## Reglas de validación y errores

Las reglas de negocio se aplican en el **modelo de dominio** y en los **servicios de aplicación**. Las excepciones se traducen a códigos HTTP en `GlobalExceptionHandler` (`@RestControllerAdvice`). Cada servicio tiene el suyo, y todos responden con el mismo formato.

### Empresas (`empresa-service`)

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre`, `sector`, `provincia` o `estado` nulos o vacíos | `400` | `El <campo> de la empresa es obligatorio` |
| Lote nulo o vacío | `400` | `La lista de empresas no puede estar vacía` |
| Identificador inexistente | `404` | `Empresa no encontrada con id {id}` |
| Borrar una empresa con contactos | `409` | `No se puede borrar la empresa {id} porque tiene contactos` |
| Borrar una empresa con oportunidades | `409` | `No se puede borrar la empresa {id} porque tiene oportunidades` |
| Borrar una empresa con actividades | `409` | `No se puede borrar la empresa {id} porque tiene actividades` |
| Borrar una empresa con el monolito caído | `500` | No se borra: no se puede comprobar si tiene datos relacionados |

### Contactos

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre` nulo o vacío | `400` | `El nombre del contacto es obligatorio` |
| `empresaId` nulo | `400` | `La empresa del contacto es obligatoria` |
| `email` sin `@` | `400` | `El email del contacto no es válido` |
| Contacto inexistente | `404` | `Contacto no encontrado con id {id}` |
| Empresa inexistente | `404` | `Empresa no encontrada con id {id}` |
| Borrar un contacto con oportunidades | `409` | `No se puede borrar el contacto {id} porque tiene oportunidades` |
| `empresa-service` caído (en contactos y oportunidades) | `500` | No se puede comprobar la empresa |

### Oportunidades

| Condición | Código | Mensaje |
| --- | --- | --- |
| `titulo` nulo o vacío | `400` | `El título de la oportunidad es obligatorio` |
| `importe` nulo | `400` | `El importe de la oportunidad es obligatorio` |
| `importe` negativo | `400` | `El importe no puede ser negativo` |
| `empresaId` nulo | `400` | `La empresa de la oportunidad es obligatoria` |
| Contacto de otra empresa | `400` | `El contacto {id} no pertenece a la empresa {id}` |
| `fase` nula en el `PATCH` | `400` | `La fase es obligatoria` |
| Oportunidad, empresa o contacto inexistentes | `404` | `… no encontrad… con id {id}` |

### Actividades (`actividad-service`)

| Condición | Código | Mensaje |
| --- | --- | --- |
| `tipo` nulo | `400` | `El tipo de la actividad es obligatorio` |
| `asunto` nulo o vacío | `400` | `El asunto de la actividad es obligatorio` |
| `fecha` nula | `400` | `La fecha de la actividad es obligatoria` |
| `empresaId` nulo | `400` | `La empresa de la actividad es obligatoria` |
| Empresa inexistente | `400` | `La empresa {id} no existe` |
| Actividad inexistente | `404` | `Actividad no encontrada con id {id}` |
| Completar una actividad ya completada | `409` | `La actividad {id} ya está completada` |
| `empresa-service` caído | `500` | No se puede comprobar la empresa |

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
  "mensaje": "No se puede borrar la empresa 1 porque tiene contactos",
  "fecha": "2026-10-29T10:15:30"
}
```

Como red de seguridad, cualquier operación que la base de datos rechace por integridad referencial también se devuelve como `409`.

---

## Pruebas

El proyecto cuenta con **156 tests automatizados**: 78 en el monolito, 34 en `empresa-service`, 20 en `actividad-service`, 21 en `api-gateway` y 3 en la librería de auditoría.

| Tipo | Clases | Qué comprueban |
| --- | --- | --- |
| **Unitarios** (JUnit 5 + Mockito) | `ContactoServiceTest`, `OportunidadServiceTest`, `UsuarioServiceTest`, `EmpresaServiceTest` y `EmpresaPaginacionTest` (en `empresa-service`) y `ActividadServiceTest` (en `actividad-service`) | Reglas de negocio de cada servicio, aislado de la base de datos: los **puertos de salida** se sustituyen por mocks |
| **Integración** (MockMvc) | `ContactoControllerIntegrationTest`, `OportunidadControllerIntegrationTest`, `AuthControllerIntegrationTest`, `RelacionesEmpresaControllerIntegrationTest`, `EmpresaIntegrationTest` (en `empresa-service`) y `ActividadControllerIntegrationTest` (en `actividad-service`) | La cadena completa con peticiones HTTP reales: controller → caso de uso → servicio → adaptador JPA → base de datos. Las llamadas a `empresa-service` se simulan con `@MockitoBean`; los endpoints `/internal` se prueban sin token |
| **Seguridad** | `SeguridadIntegrationTest` | Con tokens reales: sin token → 401, token falso → 401, `COMERCIAL` no puede borrar ni crear usuarios → 403, `ADMIN` sí; formato de los errores de seguridad y `/actuator/health` abierto, también las rutas de las probes de Kubernetes (`/liveness` y `/readiness`) |
| **Rutas del gateway** | `GatewayRutasTest` (en `api-gateway`) | Con tres servidores falsos: a qué servicio va cada URL (incluidas las de `/api/empresas/{id}/...` que no son de `empresa-service`), que `/internal` da `404`, que `/docs/...` llega al `/v3/api-docs` de cada servicio y que un servicio que no contesta da `504` |
| **Eventos (Kafka)** | `EventosEmpresaKafkaAdapterTest` (en `empresa-service`) y `EmpresaEventoListenerTest` (en el monolito y en `actividad-service`) | Con un **Kafka real** (Testcontainers): que los eventos llegan al topic `empresas` con la clave y el JSON esperados, en orden, y que el topic está compactado. En los consumidores: que cada evento crea, actualiza o borra la empresa en su copia local, también si llega repetido |
| **Auditoría** | `AuditoriaTest` (en `libs/auditoria`) | Con una aplicación mínima de prueba y PostgreSQL real: al crear se guarda el usuario, al modificar otro usuario cambia `modificado_por` pero no `creado_por`, y sin usuario se guarda `sistema`. También comprueba que la auto-configuración se carga sola |

Los tests de integración usan un **PostgreSQL de verdad** (la misma imagen `postgres:17` que Docker Compose) gracias a **Testcontainers**: al empezar, arranca un contenedor vacío, Flyway ejecuta las migraciones sobre él y, al terminar, el contenedor se borra. Así los tests comprueban también que las migraciones SQL funcionan y coinciden con las entidades. Cada test deshace sus cambios al terminar (`@Transactional`).

| Servicio | Cómo se conecta al contenedor |
| --- | --- |
| `empresa-service` | `@Testcontainers` + `@Container @ServiceConnection PostgreSQLContainer` en la clase de test |
| Monolito y `actividad-service` | URL especial en `src/test/resources/application.properties`: `jdbc:tc:postgresql:17:///...`. Todas las clases de test comparten un mismo contenedor sin tocar su código |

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
./mvnw -f microservicios/empresa-service/pom.xml test    # empresa-service
./mvnw -f microservicios/actividad-service/pom.xml test  # actividad-service
./mvnw -f microservicios/api-gateway/pom.xml test        # api-gateway

# Windows (PowerShell)
.\mvnw.cmd -f libs/auditoria/pom.xml install
.\mvnw.cmd test
.\mvnw.cmd -f microservicios/empresa-service/pom.xml test
.\mvnw.cmd -f microservicios/actividad-service/pom.xml test
.\mvnw.cmd -f microservicios/api-gateway/pom.xml test
```

Además, los endpoints se han verificado manualmente con **Postman** y **Swagger UI**.

---

## Hoja de ruta

| Fase | Funcionalidad | Estado |
| --- | --- | --- |
| 1 | Gestión de empresas (CRUD, filtros, alta en lote) | Completado |
| 1 | Filtros dinámicos combinables con JPA Specifications | Completado |
| 1 | DTOs de entrada y salida | Completado |
| 1 | Gestión centralizada de errores con respuestas 400 / 404 / 409 | Completado |
| 2 | Gestión de **contactos** asociados a cada empresa | Completado |
| 2 | Gestión de **oportunidades de venta** y embudo comercial | Completado |
| 2 | Registro de **actividades** (llamadas, reuniones, correos, tareas) | Completado |
| 2 | Documentación interactiva de la API (OpenAPI / Swagger) | Completado |
| 4 | Swagger de los tres servicios en una sola página, a través del gateway | Completado |
| 4 | **Kafka**: eventos de empresas y copias locales en el monolito y en `actividad-service` (ya no dependen de `empresa-service` por HTTP) | Completado |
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
| 4 | **Microservicio de empresas** (`empresa-service`, base de datos propia, comunicación HTTP y JWT compartido) | Completado |
| 4 | `empresa-service` en Docker Compose y en GitHub Actions | Completado |
| 4 | **Microservicio de actividades** (`actividad-service`, base de datos propia, en Docker Compose y en GitHub Actions) | Completado |
| 4 | **API Gateway** (Spring Cloud Gateway): una sola entrada para todos los servicios, en Docker Compose y en GitHub Actions | Completado |
| 4 | Perfiles `dev` / `prod` en los microservicios, healthchecks y solo el gateway expuesto en Docker | Completado |
| 4 | Validación de los datos de entrada con `@Valid` (400 con todos los errores a la vez) | Completado |
| 4 | **Auditoría** (quién y cuándo creó o modificó cada fila) en una librería común con auto-configuración | Completado |
| 4 | **Kubernetes**: manifiestos de toda la aplicación, probados en el CI con kind | Completado |
| 5 | Panel de métricas comerciales e informes | Pendiente |

---

## Limitaciones conocidas

- Un token (JWT) ya emitido no se puede anular: sigue valiendo hasta que caduca, como mucho 15 minutos (por ejemplo, después de desactivar a un usuario). Lo que sí se anula es la sesión (el *refresh token*).
- Contactos, oportunidades y actividades guardan la empresa solo por su identificador (sin clave foránea, porque las empresas están en otra base de datos). La existencia de la empresa se comprueba en la aplicación, preguntando a `empresa-service`.
- Si `empresa-service` está caído, los contactos, las oportunidades y las actividades siguen funcionando con su copia local; solo fallan las operaciones sobre las propias empresas. Si el monolito o `actividad-service` están caídos, no se pueden borrar empresas (esa comprobación sigue siendo por HTTP, porque necesita la respuesta en el momento).
- Si Kafka está caído al guardar una empresa, el evento se pierde y la copia del monolito no se entera (pendiente: patrón Outbox).
- Los endpoints `/internal/**` no piden token. En Docker están protegidos por la red (sus puertos no se publican y el gateway no los expone), pero un servicio comprometido dentro de esa red podría llamarlos; la mejora sería un token propio de servicio.
