# Build from the repository root so Maven can read the parent pom.xml:
#   docker build -f backend/Dockerfile -t kretz71/fin-radar-backend:latest .

# Stage 1: Build with root Maven Wrapper + Java 25
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY backend/pom.xml backend/pom.xml
COPY mcp-market-server/pom.xml mcp-market-server/pom.xml
COPY rag-ingestor/pom.xml rag-ingestor/pom.xml
RUN chmod +x mvnw && ./mvnw -pl backend -am dependency:go-offline -B

COPY backend/src backend/src
RUN ./mvnw -pl backend -am package -DskipTests -B

# Stage 2: Runtime image
FROM eclipse-temurin:25-jre AS runtime

WORKDIR /app
EXPOSE 8080

ENV SERVER_PORT=8080
ENV SPRING_PROFILES_ACTIVE=k8s,ollama
ENV APP_AGENT_STUB_MODE=false

COPY --from=builder /workspace/backend/target/fin-radar-backend-*.jar /app/application.jar

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/application.jar"]
