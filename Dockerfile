# ---------- Etapa 1: COMPILAR (imagen grande, con Maven y el JDK) ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# librería de auditoría: se instala en el .m2 de la imagen antes de compilar el servicio
COPY libs/auditoria /libs/auditoria
RUN mvn -q -f /libs/auditoria/pom.xml install -Dmaven.test.skip=true

# primero solo el pom.xml: así Docker guarda en caché las dependencias
# y no las vuelve a descargar si solo cambia el código
COPY pom.xml .
RUN mvn dependency:go-offline -q

# después el código, y genera el .jar (los tests ya se pasan aparte)
COPY src ./src
RUN mvn package -DskipTests -q

# ---------- Etapa 2: EJECUTAR (imagen pequeña, solo con Java) ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# curl: lo usa el healthcheck de docker-compose.yml para preguntar /actuator/health
# (la imagen de Java no lo trae). Se borra la caché de apt para que la imagen pese menos
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

# de la etapa 1 solo nos llevamos el .jar
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
