# The API image: build the Spring Boot jar, then run it on a JRE.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY squamed-core/gradlew squamed-core/settings.gradle.kts squamed-core/build.gradle.kts ./
COPY squamed-core/gradle ./gradle
RUN chmod +x gradlew
COPY squamed-core/src ./src
RUN ./gradlew bootJar --no-daemon -x test

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
