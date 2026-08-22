FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl && addgroup -S movieclub && adduser -S movieclub -G movieclub
WORKDIR /app
COPY --from=build /app/target/movie-club-api-0.1.0-SNAPSHOT.jar app.jar
RUN mkdir -p /app/uploads && chown -R movieclub:movieclub /app
USER movieclub
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
