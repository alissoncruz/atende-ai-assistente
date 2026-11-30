FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN mvn -B -pl apps/api -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget \
    && addgroup -g 10001 -S atendeai \
    && adduser -u 10001 -S -D -H -G atendeai atendeai
WORKDIR /app
COPY --from=build --chown=10001:10001 /src/apps/api/target/atendeai-api-*.jar /app/atendeai-api.jar
USER atendeai
ENV PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -q -O - "http://127.0.0.1:${PORT}/actuator/health" | grep -q '"status":"UP"'
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/atendeai-api.jar"]
