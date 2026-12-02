# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml ./
RUN mvn -B dependency:go-offline

COPY src src
RUN mvn -B package -DskipTests && \
    java -Djarmode=tools -jar target/javalab-1.0.0.jar extract --destination /app/extracted

FROM eclipse-temurin:21-jdk-alpine AS runtime
WORKDIR /app

COPY --from=build /app/extracted ./

EXPOSE 80

ENTRYPOINT ["sh", "-c", "java -XX:TieredStopAtLevel=1 -XX:MaxRAMPercentage=70.0 -Djava.security.egd=file:/dev/./urandom -Dserver.port=${PORT:-80} -jar javalab-1.0.0.jar"]
