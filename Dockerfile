# Stage 1: build the Java application with Maven
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY config ./config
COPY src ./src
RUN mvn -B clean verify

# Stage 2: minimal runtime image with only the executable JAR and JRE
FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app
ENV JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8"
COPY --from=build /app/target/cashflow.jar /app/cashflow.jar
ENTRYPOINT ["java", "-jar", "/app/cashflow.jar"]
