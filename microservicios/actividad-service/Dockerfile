# igual que el Dockerfile del monolito, pero para actividad-service.
# Se construye desde la raíz del proyecto para poder copiar libs/auditoria

# ---------- Etapa 1: COMPILAR (imagen grande, con Maven y el JDK) ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# librería de auditoría: se instala en el .m2 de la imagen antes de compilar el servicio
COPY libs/auditoria /libs/auditoria
RUN mvn -q -f /libs/auditoria/pom.xml install -Dmaven.test.skip=true

# primero solo el pom.xml: así Docker guarda en caché las dependencias
COPY microservicios/actividad-service/pom.xml .
RUN mvn dependency:go-offline -q

# después el código, y genera el .jar (los tests ya se pasan en GitHub Actions)
COPY microservicios/actividad-service/src ./src
RUN mvn package -DskipTests -q

# ---------- Etapa 2: EJECUTAR (imagen pequeña, solo con Java) ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# curl: lo usa el healthcheck de docker-compose.yml para preguntar /actuator/health
# (la imagen de Java no lo trae). Se borra la caché de apt para que la imagen pese menos
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
