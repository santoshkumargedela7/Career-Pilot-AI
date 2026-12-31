FROM node:24-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ .
RUN npm test && npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/pom.xml .
COPY backend/src src
COPY --from=ui /ui/dist/ src/main/resources/static/
RUN mvn -B -ntp clean package && mv target/careerpilot-backend-*.jar /app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app.jar app.jar
ENV BIND_ADDRESS=0.0.0.0 SECURE_COOKIE=true SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
USER 10001
ENTRYPOINT ["java","-Xms48m","-Xmx228m","-Xss512k","-XX:+UseSerialGC","-XX:ActiveProcessorCount=2","-jar","app.jar"]
