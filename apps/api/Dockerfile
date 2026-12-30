# syntax=docker/dockerfile:1.7

###############
# Build stage #
###############
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Cache dependencies first to speed up incremental builds.
COPY apps/api/pom.xml /workspace/pom.xml
COPY apps/api/.mvn /workspace/.mvn
COPY apps/api/mvnw /workspace/mvnw
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -ntp dependency:go-offline -DskipTests || true

COPY apps/api/src /workspace/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -ntp -DskipTests package \
    && cp target/*.jar /workspace/app.jar

#####################
# Runtime stage #
#####################
FROM eclipse-temurin:21-jre-alpine AS runtime

# Create non-root user.
RUN addgroup -S app && adduser -S app -G app

ENV JAVA_OPTS="" \
    SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8080 \
    JDK_JAVA_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC -Djava.security.egd=file:/dev/./urandom"

WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar
RUN chown -R app:app /app
USER app

EXPOSE 8080

# Liveness/readiness via Spring Boot actuator probes.
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
