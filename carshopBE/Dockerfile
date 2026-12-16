FROM maven:3.10-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# no root needed: the app only listens on 8080
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
