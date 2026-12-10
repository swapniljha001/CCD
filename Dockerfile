# Dockerfile - builds and runs the three-player chess game service (S5).
# Stage 1 "build": compile the project with Maven and create the standalone jar.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY joChess-1.0.1-sources ./joChess-1.0.1-sources
COPY tests ./tests
COPY config.txt .
RUN mvn --batch-mode clean package -DskipTests

# Stage 2 "run": small JRE-only image that starts the headless server.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/target/MyOpenChess-standalone.jar ./app.jar
# WebMain starts the game API without any window; the container listens on 8080.
EXPOSE 8080
# Listen on all interfaces inside the container, so the web container can reach the game.
# Outside Docker nothing changes: without JCHESS_HOST the server stays on localhost.
ENV JCHESS_HOST=0.0.0.0
CMD ["java", "-cp", "app.jar", "jchess.WebMain", "8080"]
