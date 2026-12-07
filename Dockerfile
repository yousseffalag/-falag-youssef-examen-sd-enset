# Shared image builder for every Spring Boot module. Select the module with --build-arg MODULE=...
FROM maven:3.9-eclipse-temurin-21 AS java-build
WORKDIR /workspace
COPY . .
ARG MODULE
RUN test -n "$MODULE" && mvn -B -ntp -DskipTests -pl "$MODULE" -am package

FROM eclipse-temurin:21-jre AS java-runtime
WORKDIR /app
ARG MODULE
COPY --from=java-build /workspace/${MODULE}/target/${MODULE}-1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM node:22-alpine AS frontend-build
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM nginx:alpine AS frontend-runtime
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=frontend-build /frontend/dist /usr/share/nginx/html
EXPOSE 80
