# Stage 1: build the application with the Maven wrapper
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Download Maven and the dependencies first, so Docker can cache this layer
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

# Build the JAR (the tests run during the build)
COPY src src
RUN ./mvnw -B clean package

# Stage 2: only the Java runtime and the JAR
FROM eclipse-temurin:21-jre

LABEL org.opencontainers.image.source=https://github.com/yss-g5/dai-pw2-cinema
LABEL org.opencontainers.image.description="Cinema seat booking application over TCP (HEIG-VD DAI practical work 2)"

WORKDIR /app

COPY --from=build /app/target/dai-pw2-cinema-1.0-SNAPSHOT.jar app.jar

# Default port of the protocol
EXPOSE 4815

ENTRYPOINT ["java", "-jar", "app.jar"]

# Without arguments, show the help
CMD ["--help"]
