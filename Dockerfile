# syntax=docker/dockerfile:1

# --- Build stage -------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src/ src/
RUN mvn -B -q package -DskipTests -Dspotless.check.skip=true

# --- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 heartbeatrr
USER heartbeatrr
WORKDIR /app
COPY --from=build /workspace/target/heartbeatrr-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
