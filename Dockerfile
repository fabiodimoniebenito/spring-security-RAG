# syntax=docker/dockerfile:1

# ---------- Etapa 1: compilación ----------
# Imagen con versión exacta (25.0.5.1 corrige CVE-2026-114938). Dependabot propondrá las actualizaciones.
FROM eclipse-temurin:26.0.2.1_1-jdk-noble AS build
WORKDIR /workspace

# Copiamos primero solo lo necesario para descargar dependencias: si no cambia el pom,
# Docker reutiliza esta capa en caché y el build es mucho más rápido.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

COPY src src
# Los tests ya se ejecutan en CI; aquí solo empaquetamos.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests \
 && java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination extracted

# ---------- Etapa 2: ejecución ----------
# Solo JRE (sin compilador ni Maven): imagen más pequeña y menos superficie de ataque.
FROM eclipse-temurin:26.0.2.1_1-jre-noble
WORKDIR /app

# Nunca ejecutar como root dentro del contenedor.
RUN groupadd --system app && useradd --system --gid app --no-create-home app

# Capas ordenadas de la que menos cambia (dependencias) a la que más (nuestro código).
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app
EXPOSE 8080
# La JVM respeta los límites de memoria del contenedor; usamos el 75 % para el heap.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
