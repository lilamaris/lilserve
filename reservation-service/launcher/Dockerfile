FROM eclipse-temurin:21-jre-jammy AS runtime

RUN groupadd --system app && useradd --system --gid app app

WORKDIR /app

USER app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# Local builds use the repository root as the build context.
FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
COPY --exclude=**/build --exclude=**/.gradle build-logic/ build-logic/
COPY --exclude=build kernel/ kernel/
COPY --exclude=**/build reservation-service/ reservation-service/
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon :reservation-service:launcher:bootJar

FROM runtime AS local
COPY --from=builder --chown=app:app /workspace/reservation-service/launcher/build/libs/reservation-service.jar app.jar

# CI uses the launcher directory and the JAR produced by the verify job.
FROM runtime AS ci
COPY --chown=app:app build/libs/reservation-service.jar app.jar
