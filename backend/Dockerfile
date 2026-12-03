# Multi-stage Dockerfile for TradeWise Spring Boot backend (Railway deployment).
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-Xms128m", "-Xmx220m", "-XX:MaxMetaspaceSize=110m", "-XX:+UseSerialGC", "-jar", "app.jar"]
