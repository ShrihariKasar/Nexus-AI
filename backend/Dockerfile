# ============================================================================
# Stage 1: Build with Maven & Java 21
# ============================================================================
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

# Copy Maven wrapper and pom.xml first for dependency layer caching
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copy source and build application JAR
COPY src src
RUN ./mvnw package -DskipTests -B

# ============================================================================
# Stage 2: Minimal Non-Root Java 21 Runtime
# ============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Create non-root user and group
RUN addgroup -S nexus && adduser -S -G nexus nexus

# Copy built artifact from builder
COPY --from=builder /build/target/nexus-backend-*.jar app.jar
RUN chown nexus:nexus app.jar

USER nexus:nexus

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+UseG1GC", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
