# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Secret "ca" facultatif : antivirus ou proxy qui intercepte le HTTPS
# (voir docker-compose.local.yml).
RUN --mount=type=cache,target=/root/.m2 --mount=type=secret,id=ca \
    if [ -s /run/secrets/ca ]; then \
      keytool -importcert -noprompt -cacerts -storepass changeit -alias ca-local -file /run/secrets/ca; \
    fi; \
    mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
# curl est utilisé par le healthcheck de Docker Compose
RUN command -v curl || (apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*)
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV SPRING_PROFILES_ACTIVE=docker
EXPOSE 8081
ENTRYPOINT ["java","-jar","/app/app.jar"]
