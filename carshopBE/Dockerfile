FROM maven:3.10-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# the downloaded dependencies stay in a build cache, also when pom.xml changes; no
# dependency:go-offline, it also downloads what only the checks need (Spotless, Checkstyle)
RUN --mount=type=cache,target=/root/.m2 mvn -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# no root needed: the app only listens on 8080
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
