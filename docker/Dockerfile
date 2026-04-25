# syntax=docker/dockerfile:1
ARG MODULE=auth-service

FROM eclipse-temurin:25-jdk-alpine AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN chmod +x mvnw && ./mvnw -q -pl "${MODULE}" -am package -DskipTests

FROM eclipse-temurin:25-jre-alpine
ARG MODULE
WORKDIR /app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
COPY --from=build /src/${MODULE}/target/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
