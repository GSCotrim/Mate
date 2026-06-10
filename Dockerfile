FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY backend/ backend/
WORKDIR /workspace/backend
RUN ./gradlew bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre AS runtime
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC"
WORKDIR /app
RUN useradd --system --uid 10001 mate
COPY --from=build /workspace/backend/build/libs/app.jar /app/app.jar
COPY content/ /app/content/
USER mate
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
