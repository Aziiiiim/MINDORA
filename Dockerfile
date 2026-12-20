# One image for the whole application: Spring Boot serves the API and the compiled web app,
# from the same origin (no CORS). Built by Railway from this file; see docs/deployment.md.

# ── 1. Web app ──
FROM node:24-alpine AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ── 2. Backend, with the web app as static resources ──
FROM eclipse-temurin:25-jdk AS backend
WORKDIR /backend
COPY backend/.mvn/ .mvn/
COPY backend/mvnw backend/pom.xml ./
RUN ./mvnw --batch-mode --no-transfer-progress dependency:go-offline
COPY backend/src/ src/
COPY --from=frontend /frontend/dist/ src/main/resources/static/
# Tests run in CI (they need Docker for Testcontainers), not here.
RUN ./mvnw --batch-mode --no-transfer-progress -DskipTests package \
    && cp target/mindora-backend-*.jar /backend/app.jar

# ── 3. Runtime ──
FROM eclipse-temurin:25-jre
# git fetches the private content repository when the container starts (deploy/start.sh).
RUN apt-get update \
    && apt-get install --yes --no-install-recommends git \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home mindora
WORKDIR /app
COPY --from=backend /backend/app.jar app.jar
COPY deploy/start.sh start.sh
RUN chmod +x start.sh && chown -R mindora /app
USER mindora
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["./start.sh"]
