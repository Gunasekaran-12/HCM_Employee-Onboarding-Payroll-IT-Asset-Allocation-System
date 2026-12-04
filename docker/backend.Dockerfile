# Stage 1: Build Spring Boot Fat JAR with Maven & JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build

COPY backend/pom.xml ./pom.xml
RUN mvn -B dependency:go-offline

COPY backend/src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal hardened JRE 21 runtime
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S hcmgroup && adduser -S hcmuser -G hcmgroup
WORKDIR /app

RUN mkdir -p /app/uploads/documents && chown -R hcmuser:hcmgroup /app
COPY --from=builder --chown=hcmuser:hcmgroup /build/target/*.jar app.jar

USER hcmuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
