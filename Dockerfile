# syntax=docker/dockerfile:1

# ---------- Stage 1: build the React frontend ----------
FROM node:22-alpine AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ---------- Stage 2: build the Spring Boot jar (with the frontend inside it) ----------
FROM eclipse-temurin:21-jdk AS backend
WORKDIR /backend
# Download dependencies first, in their own layer, so code changes don't re-download them.
COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
RUN ./mvnw -B -q dependency:go-offline
COPY backend/src src
# Spring Boot serves anything in classpath:/static, so the built React app becomes part of the jar.
COPY --from=frontend /frontend/dist src/main/resources/static
# Tests are run separately (they need Docker for Testcontainers); see README.
RUN ./mvnw -B -q package -DskipTests && cp target/appointment-booking-*.jar app.jar

# ---------- Stage 3: small runtime image ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Never run as root inside the container.
RUN addgroup -S app && adduser -S app -G app
COPY --from=backend /backend/app.jar app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
