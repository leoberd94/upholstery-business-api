FROM maven:3.9-eclipse-temurin-17-alpine as build
WORKDIR /app
COPY pom.xml .
COPY src src

# Usamos dummy tokens solo para que la build de Spring Boot no falle al arrancar contextos si es necesario
ENV SQUARE_LOCATION_ID=dummy-location
ENV SQUARE_APPLICATION_ID=dummy-app-id
ENV SQUARE_ENVIRONMENT=sandbox

RUN mvn package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p uploads/gallery
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]




