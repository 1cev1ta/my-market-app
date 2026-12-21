FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN ./mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S market && adduser -S market -G market
WORKDIR /app
RUN mkdir /app/data && chown -R market:market /app
COPY --from=build --chown=market:market /workspace/target/my-market-app.jar /app/app.jar
USER market
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
