# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy separated backend and frontend directories
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
COPY frontend frontend

WORKDIR /workspace/backend
RUN mvn -B -DskipTests clean package

# Runtime uses JDK (not JRE) so javax.tools.JavaCompiler is available for real Java diagnostics
FROM eclipse-temurin:21-jdk-jammy
WORKDIR /app

RUN groupadd --system appgroup && useradd --system --gid appgroup appuser
COPY --from=build /workspace/backend/target/codecomic-studio-1.0.0.jar app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8080
ENV PORT=8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
