# ==============================
# Stage 1: Build application
# ==============================
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .

RUN mvn -B dependency:go-offline

COPY src ./src

RUN mvn -B clean package -DskipTests \
    && mkdir -p /output \
    && cp target/*.jar /output/app.jar


# ==============================
# Stage 2: Runtime
# ==============================
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Install curl for health checks
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Create non-root user
RUN groupadd --system chronotrace \
    && useradd --system --gid chronotrace chronotrace

COPY --from=builder \
     --chown=chronotrace:chronotrace \
     /output/app.jar app.jar

USER chronotrace

EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["java", "-jar", "/app/app.jar"]