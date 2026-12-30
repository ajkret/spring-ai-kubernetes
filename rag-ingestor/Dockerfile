# Build from the repository root so Maven can read the parent pom.xml:
#   docker build -f rag-ingestor/Dockerfile -t kretz71/fin-radar-rag-ingestor:latest .

# Stage 1: Build with root Maven Wrapper + Java 25
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY backend/pom.xml backend/pom.xml
COPY mcp-market-server/pom.xml mcp-market-server/pom.xml
COPY rag-ingestor/pom.xml rag-ingestor/pom.xml
RUN chmod +x mvnw && ./mvnw -pl rag-ingestor -am dependency:go-offline -B

COPY rag-ingestor/src rag-ingestor/src
RUN ./mvnw -pl rag-ingestor -am package -DskipTests -B

# Stage 2: Runtime image (webless CLI CronJob — no exposed HTTP port)
FROM eclipse-temurin:25-jre AS runtime

WORKDIR /app

ENV SPRING_PROFILES_ACTIVE=k8s

COPY --from=builder /workspace/rag-ingestor/target/fin-radar-rag-ingestor-*.jar /app/application.jar

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/application.jar"]
