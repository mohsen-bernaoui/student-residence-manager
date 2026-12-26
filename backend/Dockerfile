FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /src
COPY . .
RUN ./mvnw -B -q -ntp -DskipTests package

FROM eclipse-temurin:17-jre-alpine
# The CAPTCHA draws text, which needs a font the base image does not carry.
RUN apk add --no-cache fontconfig ttf-dejavu && adduser -D -u 10001 app
USER app
WORKDIR /app
COPY --from=build /src/target/app.jar app.jar
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=20 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xmx384m", "-jar", "app.jar"]
