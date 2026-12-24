FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r -u 1001 atlasrh
COPY --from=build /workspace/target/*.war /app/application.war
USER atlasrh
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/application.war"]
