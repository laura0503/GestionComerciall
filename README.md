# Gestión Comercial — CRM

![CI](https://github.com/laura0503/GestionComerciall/actions/workflows/ci.yml/badge.svg)

Backend de un **CRM (Customer Relationship Management)** desarrollado con **Spring Boot** y **arquitectura hexagonal**, orientado a la gestión de la cartera comercial de una empresa: clientes y potenciales clientes, sus personas de contacto, las oportunidades de venta abiertas con cada uno y las actividades comerciales (llamadas, reuniones, correos y tareas).

La versión actual implementa cuatro módulos de negocio relacionados entre sí (**Empresas**, **Contactos**, **Oportunidades de venta** y **Actividades**) y un módulo de **Usuarios** que protege la API con **Spring Security y JWT**.

> **Estado:** en desarrollo activo. Consulta la [hoja de ruta](#hoja-de-ruta) para ver las funcionalidades previstas.

---

## Índice

- [Stack tecnológico](#stack-tecnológico)
- [Puesta en marcha](#puesta-en-marcha)
- [Seguridad](#seguridad)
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
| Spring Boot | 4.1.2 | Framework principal (solo en la capa de infraestructura) |
| Spring Web MVC | — | Exposición de la API REST |
| Spring Data JPA | — | Persistencia y consultas (adaptadores de salida) |
| PostgreSQL | 17 | Base de datos de la aplicación |
| Docker Compose | — | Arranque de PostgreSQL en un contenedor |
| H2 Database | — | Base de datos en memoria para los tests |
| Spring Security + OAuth2 Resource Server | — | Autenticación con tokens JWT y autorización por roles |
| BCrypt | — | Cifrado de contraseñas |
| springdoc-openapi | 3.1.1 | Documentación interactiva de la API (Swagger UI) |
| JUnit 5 + Mockito | — | Tests unitarios |
| MockMvc | — | Tests de integración de la API |
| Lombok | — | Reducción de código repetitivo |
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
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer usuario administrador, que se crea automáticamente al arrancar si no existe |

```bash
cp .env.example .env
```

**2. Arrancar PostgreSQL** (desde la raíz del proyecto):

```bash
docker compose up -d
```

**3. Arrancar la aplicación:**

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows (PowerShell)
.\mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

### Ejecución completa con Docker (sin instalar Java)

La aplicación también se puede ejecutar en un contenedor. El `Dockerfile` compila el proyecto en una primera etapa (Maven + JDK) y lo ejecuta en una imagen ligera que solo contiene el JRE.

```bash
docker compose --profile app up -d --build
```

Este comando arranca PostgreSQL y la API, que espera a que la base de datos esté lista (`healthcheck`). Sin `--profile app`, `docker compose up -d` arranca solo PostgreSQL, para desarrollar ejecutando la aplicación desde el IDE.

### Documentación interactiva (Swagger)

Con la aplicación arrancada, la documentación de todos los endpoints está en:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Especificación OpenAPI (JSON):** `http://localhost:8080/v3/api-docs`

### Estado de la aplicación (Actuator)

`GET http://localhost:8080/actuator/health` devuelve `{"status":"UP"}` si la aplicación y la base de datos funcionan. Es público y no muestra detalles internos; lo usan herramientas como Docker o Kubernetes para saber si un servicio está vivo.

### Perfiles

| Perfil | Cuándo | Diferencia |
| --- | --- | --- |
| `dev` | Por defecto al arrancar en local | Muestra en el log el SQL que lanza Hibernate |
| `prod` | En el contenedor Docker (`SPRING_PROFILES_ACTIVE=prod`) | Sin SQL en el log |

Desde Swagger UI se pueden probar las peticiones directamente desde el navegador. Como la API está protegida, primero hay que obtener un token (ver [Seguridad](#seguridad)) y pegarlo en el botón **Authorize**.

### Base de datos

La aplicación usa **PostgreSQL 17** en un contenedor Docker definido en `docker-compose.yml`. Spring Boot lee las credenciales del mismo archivo `.env` que usa Docker (`spring.config.import`), así que se configuran en un único sitio.

| Parámetro | Valor |
| --- | --- |
| Host y puerto | `localhost:5433` (se usa el 5433 para no chocar con un PostgreSQL instalado localmente en el 5432) |
| Base de datos | `gestiondb` |
| Usuario / contraseña | Los definidos en `.env` (`DB_USER`, `DB_PASSWORD`) |

Los datos se guardan en el volumen de Docker `pgdata`, de modo que **se conservan aunque se borre el contenedor**. El esquema se crea y actualiza automáticamente al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

| Comando | Efecto |
| --- | --- |
| `docker compose up -d` | Arranca PostgreSQL en segundo plano |
| `docker compose down` | Detiene y elimina el contenedor (los datos se conservan) |
| `docker compose down -v` | Elimina también el volumen: **borra todos los datos** |
| `docker exec -it gestionComercial psql -U <usuario> -d gestiondb` | Abre la consola SQL de PostgreSQL |

Los tests usan una base de datos H2 en memoria independiente, por lo que no necesitan Docker y nunca modifican estos datos.

---

## Seguridad

La API está protegida con **Spring Security** y **tokens JWT**. Todas las peticiones, salvo el login y la documentación, necesitan un token válido.

### Flujo

```
1. POST /api/auth/login { email, password }  ──►  { token, email, rol }
2. Cualquier petición + cabecera "Authorization: Bearer <token>"
3. Spring Security valida la firma y la caducidad del token  ──►  sin token o token no válido: 401
4. Lee el rol del token y aplica las reglas                   ──►  sin permiso: 403
```

### Roles y permisos

| Acción | Sin token | `COMERCIAL` | `ADMIN` |
| --- | --- | --- | --- |
| `POST /api/auth/login` | ✅ | ✅ | ✅ |
| Swagger UI y `/v3/api-docs` | ✅ | ✅ | ✅ |
| Consultar, crear y modificar datos | 401 | ✅ | ✅ |
| Borrar cualquier recurso (`DELETE`) | 401 | 403 | ✅ |
| Crear usuarios (`POST /api/auth/registro`) | 401 | 403 | ✅ |

El primer `ADMIN` se crea automáticamente al arrancar con los datos de `ADMIN_EMAIL` y `ADMIN_PASSWORD`. A partir de ahí, solo un administrador puede dar de alta usuarios nuevos; si no se indica rol, el usuario se crea como `COMERCIAL`.

### Detalles de implementación

- **Contraseñas cifradas con BCrypt.** Nunca se guardan ni se devuelven en texto plano.
- **Tokens JWT firmados con HS256** usando `JWT_SECRETO`. Contienen el email (`sub`), el rol (`rol`) y la fecha de caducidad (60 minutos). El servidor no guarda sesiones (*stateless*): cada petición se valida por su firma.
- **Errores de seguridad con el formato común.** Los 401 y 403 que genera Spring Security antes de llegar a los controladores se devuelven con el mismo JSON que el resto de errores (`RespuestaErrorSeguridad`).
- **Clave y algoritmo en un solo sitio** (`config/JwtConfig`): el mismo `SecretKey` se usa para firmar y para validar los tokens.
- **Mismo mensaje para email inexistente y contraseña incorrecta** (`401 Email o contraseña incorrectos`), para no revelar qué emails están registrados.
- **Encaje en la arquitectura hexagonal:** el módulo `usuario` define los puertos `CifradorPasswordPort` y `GeneradorTokenPort`, implementados en infraestructura por `BCryptCifradorAdapter` y `JwtGeneradorTokenAdapter`. Las reglas de acceso viven en `config/SecurityConfig`, de modo que los controladores de negocio no cambian.

### Usar el token en Swagger

1. Ejecutar `POST /api/auth/login` con el email y la contraseña.
2. Copiar el valor de `token` de la respuesta.
3. Pulsar **Authorize**, pegar el token y confirmar. Swagger lo enviará en todas las peticiones.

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

Cada módulo es independiente y tiene la misma estructura:

```
com.gestioncomercial.gestion_comercial
├── empresa/
│   ├── domain/
│   │   ├── model/          Empresa (modelo con sus reglas de negocio)
│   │   └── exception/      Excepciones de negocio
│   ├── application/
│   │   ├── port/in/        Casos de uso (lo que se le puede pedir al módulo)
│   │   ├── port/out/       Lo que el módulo necesita del exterior
│   │   └── service/        Implementación de los casos de uso (sin Spring)
│   └── infrastructure/
│       ├── web/            Controller REST + DTOs (adaptador de entrada)
│       ├── persistence/    Entidad JPA, repositorio, mapper y adaptadores de salida
│       └── config/         Registro del servicio como bean de Spring
├── contacto/               (misma estructura)
├── oportunidad/            (misma estructura)
├── actividad/              (misma estructura)
├── usuario/                (misma estructura + infrastructure/security: BCrypt y JWT)
├── exception/              Gestión común de errores (GlobalExceptionHandler)
└── config/                 Configuración común (OpenAPI y Spring Security)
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

- **Relaciones por identificador en el dominio.** El modelo de dominio guarda solo el `id` de las entidades relacionadas (`empresaId`, `contactoId`). Las relaciones `@ManyToOne` existen únicamente en las entidades JPA, de modo que la base de datos conserva sus claves foráneas sin acoplar los módulos entre sí.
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

- Una **empresa** tiene muchos **contactos**, **oportunidades** y **actividades**.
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

### Empresas

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/empresas` | Listar todas las empresas | `200` |
| `GET` | `/api/empresas/{id}` | Obtener una empresa | `200` |
| `GET` | `/api/empresas/buscar` | Búsqueda con filtros combinables (`nombre`, `sector`, `provincia`, `estado`) | `200` |
| `GET` | `/api/empresas/provincia/{provincia}` | Filtrar por provincia | `200` |
| `GET` | `/api/empresas/sector/{sector}` | Filtrar por sector | `200` |
| `POST` | `/api/empresas` | Registrar una empresa | `201` |
| `POST` | `/api/empresas/lote` | Registrar varias empresas en una única operación | `201` |
| `PUT` | `/api/empresas/{id}` | Actualizar una empresa | `200` |
| `DELETE` | `/api/empresas/{id}` | Eliminar una empresa (sin contactos, oportunidades ni actividades) | `204` |

### Contactos

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/contactos` | Listar todos los contactos | `200` |
| `GET` | `/api/contactos/{id}` | Obtener un contacto | `200` |
| `GET` | `/api/empresas/{empresaId}/contactos` | Contactos de una empresa | `200` |
| `POST` | `/api/contactos` | Registrar un contacto | `201` |
| `PUT` | `/api/contactos/{id}` | Actualizar un contacto (puede cambiar de empresa) | `200` |
| `DELETE` | `/api/contactos/{id}` | Eliminar un contacto (sin oportunidades) | `204` |

### Oportunidades

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/oportunidades` | Listar todas; admite `?fase=PROPUESTA` | `200` |
| `GET` | `/api/oportunidades/{id}` | Obtener una oportunidad | `200` |
| `GET` | `/api/empresas/{empresaId}/oportunidades` | Oportunidades de una empresa | `200` |
| `POST` | `/api/oportunidades` | Registrar una oportunidad | `201` |
| `PUT` | `/api/oportunidades/{id}` | Actualizar una oportunidad | `200` |
| `PATCH` | `/api/oportunidades/{id}/fase` | Mover la oportunidad a otra fase | `200` |
| `DELETE` | `/api/oportunidades/{id}` | Eliminar una oportunidad | `204` |

### Actividades

| Método | Endpoint | Descripción | Respuesta |
| --- | --- | --- | --- |
| `GET` | `/api/actividades/{id}` | Obtener una actividad | `200` |
| `GET` | `/api/actividades/vencidas` | Actividades pendientes cuya fecha ya ha pasado | `200` |
| `GET` | `/api/empresas/{empresaId}/actividades` | Actividades de una empresa | `200` |
| `POST` | `/api/actividades` | Registrar una actividad | `201` |
| `PATCH` | `/api/actividades/{id}/completar` | Marcar la actividad como completada | `200` |
| `DELETE` | `/api/actividades/{id}` | Eliminar una actividad | `204` |

### Ejemplos de uso

**Registrar empresas en lote**

```bash
curl -X POST http://localhost:8080/api/empresas/lote \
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
curl "http://localhost:8080/api/empresas/buscar?provincia=Madrid&sector=Tecnología"
```

**Registrar un contacto**

```bash
curl -X POST http://localhost:8080/api/contactos \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana","apellidos":"López García","cargo":"Directora de compras","email":"ana@acme.com","empresaId":1}'
```

**Registrar una oportunidad y avanzarla en el embudo**

```bash
curl -X POST http://localhost:8080/api/oportunidades \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Renovación de 50 licencias","importe":12000.50,"fechaCierrePrevista":"2026-12-15","empresaId":1,"contactoId":1}'

curl -X PATCH http://localhost:8080/api/oportunidades/1/fase \
  -H "Content-Type: application/json" \
  -d '{"fase":"NEGOCIACION"}'
```

**Registrar y completar una actividad**

```bash
curl -X POST http://localhost:8080/api/actividades \
  -H "Content-Type: application/json" \
  -d '{"tipo":"LLAMADA","asunto":"Llamar para cerrar el presupuesto","fecha":"2026-11-20T10:00:00","empresaId":1}'

curl -X PATCH http://localhost:8080/api/actividades/1/completar
```

**Consultas relacionadas**

```bash
curl http://localhost:8080/api/empresas/1/contactos
curl http://localhost:8080/api/empresas/1/oportunidades
curl http://localhost:8080/api/empresas/1/actividades
curl "http://localhost:8080/api/oportunidades?fase=PROPUESTA"
curl http://localhost:8080/api/actividades/vencidas
```

---

## Reglas de validación y errores

Las reglas de negocio se aplican en el **modelo de dominio** y en los **servicios de aplicación**. Las excepciones se traducen a códigos HTTP en `GlobalExceptionHandler` (`@RestControllerAdvice`).

### Empresas

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre`, `sector`, `provincia` o `estado` nulos o vacíos | `400` | `El <campo> de la empresa es obligatorio` |
| Lote nulo o vacío | `400` | `La lista de empresas no puede estar vacía` |
| Identificador inexistente | `404` | `Empresa no encontrada con id {id}` |
| Borrar una empresa con contactos | `409` | `No se puede borrar la empresa {id} porque tiene contactos` |
| Borrar una empresa con oportunidades | `409` | `No se puede borrar la empresa {id} porque tiene oportunidades` |
| Borrar una empresa con actividades | `409` | `No se puede borrar la empresa {id} porque tiene actividades` |

### Contactos

| Condición | Código | Mensaje |
| --- | --- | --- |
| `nombre` nulo o vacío | `400` | `El nombre del contacto es obligatorio` |
| `empresaId` nulo | `400` | `La empresa del contacto es obligatoria` |
| `email` sin `@` | `400` | `El email del contacto no es válido` |
| Contacto inexistente | `404` | `Contacto no encontrado con id {id}` |
| Empresa inexistente | `404` | `Empresa no encontrada con id {id}` |
| Borrar un contacto con oportunidades | `409` | `No se puede borrar el contacto {id} porque tiene oportunidades` |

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

### Actividades

| Condición | Código | Mensaje |
| --- | --- | --- |
| `tipo` nulo | `400` | `El tipo de la actividad es obligatorio` |
| `asunto` nulo o vacío | `400` | `El asunto de la actividad es obligatorio` |
| `fecha` nula | `400` | `La fecha de la actividad es obligatoria` |
| `empresaId` nulo | `400` | `La empresa de la actividad es obligatoria` |
| Empresa inexistente | `400` | `La empresa {id} no existe` |
| Actividad inexistente | `404` | `Actividad no encontrada con id {id}` |
| Completar una actividad ya completada | `409` | `La actividad {id} ya está completada` |

### Autenticación

| Método | Endpoint | Acceso | Descripción |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Público | Devuelve un token JWT junto con el email y el rol |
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

El proyecto cuenta con **70 tests automatizados**:

| Tipo | Clases | Qué comprueban |
| --- | --- | --- |
| **Unitarios** (JUnit 5 + Mockito) | `EmpresaServiceTest`, `ContactoServiceTest`, `OportunidadServiceTest`, `ActividadServiceTest`, `UsuarioServiceTest` | Reglas de negocio de cada servicio, aislado de la base de datos: los **puertos de salida** se sustituyen por mocks |
| **Integración** (MockMvc) | `EmpresaControllerIntegrationTest`, `ContactoControllerIntegrationTest`, `OportunidadControllerIntegrationTest`, `ActividadControllerIntegrationTest`, `AuthControllerIntegrationTest` | La cadena completa con peticiones HTTP reales: controller → caso de uso → servicio → adaptador JPA → base de datos |
| **Seguridad** | `SeguridadIntegrationTest` | Con tokens reales: sin token → 401, token falso → 401, `COMERCIAL` no puede borrar ni crear usuarios → 403, `ADMIN` sí; formato de los errores de seguridad y `/actuator/health` abierto |
| **Arranque** | `GestionComercialApplicationTests` | Que la aplicación arranca y Spring conecta todos los puertos con sus adaptadores |

Los tests de integración usan una base de datos H2 **en memoria** y deshacen sus cambios al terminar cada test (`@Transactional`). Los tests de negocio simulan un usuario autenticado con `@WithMockUser`; la seguridad se prueba aparte con tokens reales.

Los tests se ejecutan automáticamente en **GitHub Actions** en cada push y pull request a `main`.

```bash
# Linux / macOS
./mvnw test

# Windows (PowerShell)
.\mvnw.cmd test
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
| 2 | Tests unitarios (JUnit + Mockito) y de integración (MockMvc) | Completado |
| 2 | Migración a **arquitectura hexagonal** | Completado |
| 3 | Base de datos **PostgreSQL** con **Docker Compose** | Completado |
| 3 | **Usuarios, autenticación y roles** (Spring Security + JWT) | Completado |
| 3 | Integración continua con **GitHub Actions** | Completado |
| 3 | Paginación y ordenación de resultados | Pendiente |
| 4 | Panel de métricas comerciales e informes | Pendiente |

---

## Limitaciones conocidas

- Los tokens no se pueden revocar antes de que caduquen (no hay lista de tokens invalidados ni *refresh tokens*).
- No hay endpoints para listar, modificar o desactivar usuarios.
- El esquema lo genera Hibernate (`ddl-auto=update`); no hay migraciones versionadas (Flyway o Liquibase).
- Las actividades guardan la empresa solo por su identificador (sin clave foránea en la base de datos); la existencia de la empresa se comprueba en la aplicación al registrar la actividad y al intentar borrar la empresa.
