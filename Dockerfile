# syntax=docker/dockerfile:1

# ---- Stage 1: build the executable JAR (Maven, JDK and sources stay here) ----
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./
COPY config ./config
COPY src ./src
RUN mvn -B -ntp clean package -DskipTests

# ---- Stage 2: minimal runtime image with only the JAR and a JRE ----
FROM eclipse-temurin:17-jre-alpine AS runtime
ARG APP_VERSION=dev
LABEL org.opencontainers.image.title="cashflow" \
      org.opencontainers.image.description="CashFlow console application for personal finance tracking" \
      org.opencontainers.image.source="https://github.com/belookii/cashflow" \
      org.opencontainers.image.version="${APP_VERSION}"
WORKDIR /app
ENV LANG=C.UTF-8 \
    LC_ALL=C.UTF-8 \
    JAVA_TOOL_OPTIONS="-Dfile.encoding=UTF-8" \
    APP_VERSION=${APP_VERSION}
RUN addgroup -S cashflow \
    && adduser -S -G cashflow -h /app cashflow \
    && mkdir -p /app/data \
    && chown -R cashflow:cashflow /app
COPY --from=build --chown=cashflow:cashflow /build/target/cashflow.jar /app/cashflow.jar
USER cashflow
VOLUME ["/app/data"]
HEALTHCHECK --interval=30s --timeout=5s --start-period=5s --retries=3 \
    CMD java -jar /app/cashflow.jar --version || exit 1
ENTRYPOINT ["java", "-jar", "/app/cashflow.jar"]
CMD ["/app/data"]
