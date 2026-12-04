# syntax=docker/dockerfile:1

# ---------------------------------------------------------------- build stage
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Dependencies resolve into a BuildKit cache mount, so a source-only change
# does not re-download the world.
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp clean package -DskipTests

# -------------------------------------------------------------- runtime stage
FROM eclipse-temurin:21-jre-alpine AS runtime

# Run as an unprivileged user: a JVM web app never needs root.
RUN addgroup -S helpdesk && adduser -S -G helpdesk helpdesk

WORKDIR /app
COPY --from=build --chown=helpdesk:helpdesk /build/target/*.jar app.jar
USER helpdesk

EXPOSE 8080

# MaxRAMPercentage lets the JVM size its heap from the container's cgroup
# limit instead of the host's total memory.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"

HEALTHCHECK --interval=15s --timeout=3s --start-period=45s --retries=5 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
