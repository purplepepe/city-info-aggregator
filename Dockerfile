# jeden Dockerfile dla wszystkich serwisów

# etap 1: budowanie jara wybranego modułu razem z rodzicem (-am)
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /app
COPY . .
# cache katalogu .m2 - zależności Mavena nie są pobierane od nowa przy każdym buildzie
RUN --mount=type=cache,target=/root/.m2 mvn -q -pl ${MODULE} -am package -DskipTests

# etap 2: lekki obraz uruchomieniowy - tylko JRE i gotowy jar
FROM eclipse-temurin:21-jre
ARG MODULE
# curl potrzebny do healthchecka w docker-compose
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/${MODULE}/target/${MODULE}-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]