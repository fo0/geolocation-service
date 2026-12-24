FROM eclipse-temurin:25-jre-alpine
RUN apk add --no-cache tzdata && addgroup -S app && adduser -S -G app app
ENV TZ=Europe/Berlin
ARG JAR_FILE=target/geolocation-service-*.jar
COPY --chown=app:app ${JAR_FILE} /app.jar
USER app
ENTRYPOINT ["java","-XX:+UseStringDeduplication","-jar","/app.jar"]