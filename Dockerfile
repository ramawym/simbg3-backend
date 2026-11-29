FROM docker.io/library/eclipse-temurin:25-jre-noble
WORKDIR /app
COPY app.jar app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "app.jar"]
