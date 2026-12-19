# syntax=docker/dockerfile:1
# =====================================================================
# Sesi 16 - image accounting-ai-service
#   docker build -t accounting-ai-service:1.0 .
# Hardening: multi-stage (tanpa JDK/Maven di runtime), JRE alpine, user non-root, Swagger mati.
# Model AI TIDAK dibundel: aplikasi memanggil Ollama internal lewat OLLAMA_BASE_URL (data tetap di jaringan sendiri).
# =====================================================================
FROM maven:3.10.0-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package -DskipTests
RUN java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination target/extracted

FROM eclipse-temurin:25-jre-alpine AS runtime
LABEL org.opencontainers.image.title="accounting-ai-service" \
      org.opencontainers.image.source="https://github.com/hendisantika/belajar-sesi16"
WORKDIR /app
# UID/GID numerik 10001: Kubernetes runAsNonRoot hanya bisa memverifikasi user numerik (k8s/app-deployment.yaml)
RUN apk upgrade --no-cache && addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
COPY --from=build --chown=10001:10001 /src/target/extracted/dependencies/ ./
COPY --from=build --chown=10001:10001 /src/target/extracted/spring-boot-loader/ ./
COPY --from=build --chown=10001:10001 /src/target/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=10001:10001 /src/target/extracted/application/ ./
USER 10001:10001

EXPOSE 8086
# Secret (APP_JWT_SECRET, DB_PASS) disuntik saat runtime dari Secret/Vault, BUKAN di image.
ENV SWAGGER_ENABLED=false \
    OLLAMA_PULL_STRATEGY=never \
    JAVA_TOOL_OPTIONS="-XX:+UseG1GC -XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s \
  CMD wget -qO- http://127.0.0.1:8086/actuator/health/liveness || exit 1

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
