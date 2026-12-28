
FROM maven:3.9.11-eclipse-temurin-25 AS build

WORKDIR /app

COPY settings.xml /root/.m2/settings.xml
COPY . .

RUN mvn -B -s /root/.m2/settings.xml clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/gov-assist-backend-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
