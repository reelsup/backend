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
RUN --mount=type=cache,target=/home/gradle/.gradle \
    ./gradlew :${MODULE}:bootJar --no-daemon -x test

# Stage 2: Extract layered JAR
FROM eclipse-temurin:21-jdk-alpine AS extractor
WORKDIR /app
ARG MODULE
COPY --from=builder /app/${MODULE}/build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# Stage 3: Runtime
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S -g 1001 app && adduser -S -u 1001 -G app app
USER app
WORKDIR /app
COPY --from=extractor /app/extracted/dependencies/ ./
COPY --from=extractor /app/extracted/spring-boot-loader/ ./
COPY --from=extractor /app/extracted/snapshot-dependencies/ ./
COPY --from=extractor /app/extracted/application/ ./
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
