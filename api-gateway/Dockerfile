FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY target/api-gateway.jar api-gateway.jar

EXPOSE 8765

ENTRYPOINT ["java","-jar","api-gateway.jar"]