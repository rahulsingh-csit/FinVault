FROM node:24-bookworm-slim AS ui
WORKDIR /project/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/main.jsx ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /project
COPY pom.xml .
COPY .mvn/render-settings.xml /tmp/render-settings.xml
COPY src ./src
COPY --from=ui /project/src/main/resources/static/app.js src/main/resources/static/app.js
RUN mvn -B -ntp -s /tmp/render-settings.xml package || mvn -B -ntp -U package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /project/target/finvault-0.1.0.jar app.jar
USER 10001
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java","-Xmx235m","-XX:ActiveProcessorCount=2","-Xss512k","-jar","app.jar"]
