# syntax=docker/dockerfile:1
#
# Production image (used by Render and docker-compose).
# Tuned for small machines like Render's free plan (0.1 CPU, 512 MB):
#   - class data sharing (CDS) archive created at build time → ~3x faster startup
#   - dependencies in their own layer → redeploys only upload the small app layer

# ── 1. Build the React frontend ─────────────────────────────
FROM node:20-alpine AS frontend
WORKDIR /fe
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# ── 2. Build the Spring Boot jar (frontend bundled as static files) ──
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY pom.xml ./
# Download only what the app needs at runtime; this layer is reused while pom.xml is unchanged.
RUN mvn -B -q dependency:resolve -DincludeScope=runtime
COPY src ./src
COPY --from=frontend /fe/dist ./src/main/resources/static
# Tests run in CI (GitHub Actions), not during deploys.
RUN mvn -B -q -Dmaven.test.skip=true package \
 && java -Djarmode=tools -jar target/monopoly.jar extract --destination /app/extracted

# ── 3. Small runtime image ─────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app

# Libraries first (rarely change), then our own code.
COPY --from=backend /app/extracted/lib ./lib
COPY --from=backend /app/extracted/monopoly.jar ./app.jar

# Same flags at build time and at runtime: the CDS archive only matches identical settings.
# TieredStopAtLevel=1 keeps the JIT cheap, which matters a lot on a 0.1 CPU machine.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"

# Training run: start the app once (it stops right after startup) and save the loaded classes.
# If this ever fails, the app still works - it just starts slower.
# (It uses a throwaway in-memory database so nothing is written into the image.)
RUN java $JAVA_OPTS -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh \
        -Dspring.datasource.url=jdbc:h2:mem:cds -jar app.jar > /tmp/cds.log 2>&1 \
 || echo "CDS training failed - continuing without it"; rm -f /tmp/cds.log

# Accounts database (H2 file) when no DATABASE_URL is set; mount a volume here to keep it.
RUN mkdir -p /app/data && chown app:app /app/data
VOLUME /app/data

USER app
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s CMD wget -qO- http://localhost:${PORT}/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -XX:SharedArchiveFile=app.jsa -Xlog:cds=off -Xlog:cds+dynamic=off -jar app.jar"]
