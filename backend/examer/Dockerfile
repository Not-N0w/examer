FROM eclipse-temurin:27-jdk AS build
WORKDIR /app

COPY --chmod=755 gradlew ./
COPY gradle/ gradle/
COPY build.gradle settings.gradle ./
COPY src/main/ src/main/

RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:27-jre
WORKDIR /app

COPY --from=build /app/build/libs/*.jar app.jar

USER 10001:10001
ENTRYPOINT ["java", "-jar", "app.jar"]
