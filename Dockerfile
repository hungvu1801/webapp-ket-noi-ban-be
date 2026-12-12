# Multi-stage build for the matching-demo Spring Boot application.
# Stage 1 compiles the fat JAR; stage 2 runs it on a JRE-only image.

FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src

COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --uid 10001 --no-create-home appuser

COPY --from=build /src/target/matching-demo-1.0.0.jar /app/app.jar

USER appuser
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
