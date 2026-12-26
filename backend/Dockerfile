# Etape 1 : construction du jar (Maven et le JDK restent hors de l'image finale)
FROM maven:3.9.16-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
# Dependances dans une couche a part : reutilisee tant que pom.xml ne change pas
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
# Les tests sont deja lances par le pipeline avant cette etape
RUN mvn -B -ntp package -DskipTests

# Etape 2 : execution, avec Java seul
FROM eclipse-temurin:17.0.21.1_2-jre-noble
WORKDIR /app
RUN useradd --uid 10001 --no-create-home spring
COPY --from=build /build/target/backend-*.jar app.jar
USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
