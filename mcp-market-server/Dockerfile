# Build from the repository root so Maven can read the parent pom.xml:
#   docker build -f mcp-market-server/Dockerfile -t kretz71/fin-radar-mcp-server:latest .

# Stage 1: Build with root Maven Wrapper + Java 25
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY backend/pom.xml backend/pom.xml
COPY mcp-market-server/pom.xml mcp-market-server/pom.xml
COPY rag-ingestor/pom.xml rag-ingestor/pom.xml
RUN chmod +x mvnw && ./mvnw -pl mcp-market-server -am dependency:go-offline -B

COPY mcp-market-server/src mcp-market-server/src
RUN ./mvnw -pl mcp-market-server -am package -DskipTests -B

# Stage 2: Runtime image
FROM eclipse-temurin:25-jre AS runtime

WORKDIR /app
EXPOSE 8081

ENV SERVER_PORT=8081

COPY --from=builder /workspace/mcp-market-server/target/mcp-market-server-*.jar /app/application.jar

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/application.jar"]
