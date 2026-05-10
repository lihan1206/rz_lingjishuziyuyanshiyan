FROM maven:3.9-eclipse-temurin-17-alpine AS builder
WORKDIR /app
COPY settings.xml /usr/share/maven/ref/settings.xml
COPY pom.xml .
COPY src ./src
RUN mvn -s /usr/share/maven/ref/settings.xml -q -DskipTests package

FROM maven:3.9-eclipse-temurin-17-alpine
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=builder /app/target/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
