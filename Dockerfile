FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN sh mvnw -B package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/soporte-tickets-0.1.0-SNAPSHOT.jar /app/app.jar
USER 10001
ENV SPRING_PROFILES_ACTIVE=demo
ENV DEMO_BIND_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
