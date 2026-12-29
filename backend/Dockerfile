# syntax=docker/dockerfile:1

# ── Stage 1: build ────────────────────────────────────────────────────────────
# The cache mount keeps /root/.m2 across builds through BuildKit, so a pom.xml
# change only downloads the new dependencies.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copying pom.xml alone keeps the dependency layer cached when only sources change.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -B

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests -B

# ── Stage 2: dev runtime image ────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS dev
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=dev"]

# ── Stage 3: prod runtime image ───────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS prod
WORKDIR /app
# wget is not in the alpine JRE image and the compose healthcheck needs it.
# Drawing (pages of a thesis, pictures of shared links) needs fontconfig, and the fonts PDFs do not embed.
RUN apk add --no-cache wget fontconfig ttf-dejavu ttf-liberation
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=prod"]
