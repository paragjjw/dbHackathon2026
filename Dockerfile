# syntax=docker/dockerfile:1

# ============================================================================
# Stage 1 — Build the Angular frontend
# ============================================================================
FROM node:20-alpine AS frontend
WORKDIR /app/frontend

# Install dependencies first (better layer caching).
# No package-lock.json is committed, so use `npm install` to resolve versions.
COPY frontend/package.json ./
RUN npm install

# Build the production bundle
COPY frontend/ ./
RUN npm run build

# ============================================================================
# Stage 2 — Build the Spring Boot fat jar (with the Angular app bundled in)
# =========================================================================
FROM maven:3.9-eclipse-temurin-17 AS backend
WORKDIR /app

# Resolve dependencies first (better layer caching)
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline

# Copy backend sources
COPY backend/src ./src

# Drop the compiled Angular app into Spring Boot's static resources so the
# single jar serves both the API and the UI.
COPY --from=frontend /app/frontend/dist/frontend/browser/ ./src/main/resources/static/

RUN mvn -q -B clean package -DskipTests

# ============================================================================
# Stage 3 — Minimal runtime image
# ============================================================================
FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app

           # Run as a non-root user
RUN groupadd --system app && useradd --system --gid app app

COPY --from=backend /app/target/dblens.jar app.jar
RUN chown -R app:app /app
USER app

           # Cloud Run injects the PORT env var (defaults to 8080); Spring Boot binds to it.
ENV PORT=8080
ENV JAVA_OPTS=""
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT} -jar /app/app.jar"]

