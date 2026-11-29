
# Build stage
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY . .

ARG SERVICE

RUN mvn -B -pl ${SERVICE} -am clean package -DskipTests \
    && JAR_FILE=$(find /workspace/${SERVICE}/target -maxdepth 1 -type f -name '*.jar' ! -name 'original-*' | head -n 1) \
    && test -n "$JAR_FILE" \
    && cp "$JAR_FILE" /workspace/app.jar

# Run stage
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /workspace/app.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
