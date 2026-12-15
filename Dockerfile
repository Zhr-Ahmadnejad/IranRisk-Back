FROM public.ecr.aws/docker/library/maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM public.ecr.aws/docker/library/eclipse-temurin:21-jre-alpine AS runtime

RUN addgroup -g 10001 -S app && adduser -S -u 10001 -G app app \
    && apk add --no-cache wget

WORKDIR /app
COPY --from=build /app/target/iranrisk-backend-*.jar /app/app.jar
# The app user must be able to create files under this directory.
# A later compose volume mounted here has to be writable by that same user.
RUN mkdir -p /app/data/uploads/resume /app/data/uploads/android-apk /app/data/uploads/tmp \
    && chown -R app:app /app/app.jar /app/data

ENV UPLOAD_DIR=/app/data/uploads
USER app
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health >/dev/null || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
