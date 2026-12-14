FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
COPY open-iot-common/pom.xml open-iot-common/
COPY open-iot-core/pom.xml open-iot-core/
COPY open-iot-protocol/pom.xml open-iot-protocol/
COPY open-iot-app/pom.xml open-iot-app/
RUN mvn -B dependency:go-offline
COPY open-iot-common open-iot-common
COPY open-iot-core open-iot-core
COPY open-iot-protocol open-iot-protocol
COPY open-iot-app open-iot-app
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/open-iot-app/target/open-iot-app-1.0.0.jar app.jar
EXPOSE 8080 9001
ENTRYPOINT ["java", "-jar", "app.jar"]
