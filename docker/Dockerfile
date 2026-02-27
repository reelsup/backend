ARG MODULE=api

# Stage 1: Build
FROM gradle:8.14-jdk21 AS builder
WORKDIR /app
COPY gradle/ gradle/
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY build-logic/ build-logic/
COPY common/ common/
ARG MODULE
COPY ${MODULE}/ ${MODULE}/
# bootJar가 disabled인 모듈(batch 등)은 jar task로 fallback
RUN --mount=type=cache,target=/home/gradle/.gradle \
    ./gradlew :${MODULE}:bootJar --no-daemon -x test 2>/dev/null \
    || ./gradlew :${MODULE}:jar --no-daemon -x test

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S -g 1001 app && adduser -S -u 1001 -G app app
USER app
WORKDIR /app
ARG MODULE
COPY --from=builder /app/${MODULE}/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
