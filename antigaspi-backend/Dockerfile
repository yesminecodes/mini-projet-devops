# ---- Étape 1 : compilation (JDK + Maven) ----
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Étape 2 : exécution (JRE seul, utilisateur non root) ----
FROM eclipse-temurin:17.0.13_11-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 1001 app \
    && useradd --system --uid 1001 --gid app --no-create-home app \
    && mkdir -p /app/uploads \
    && chown app:app /app/uploads
WORKDIR /app
COPY --from=build --chown=app:app /app/target/antigaspi-backend-*.jar app.jar

USER app
ENV APP_PHOTOS_DIR=/app/uploads
EXPOSE 8081

HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
  CMD curl -fs http://localhost:8081/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
