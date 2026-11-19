FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY target/cart-service.jar cart-service.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "cart-service.jar"]