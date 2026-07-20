FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon clean installDist

FROM eclipse-temurin:21-jre
RUN useradd --create-home --uid 10001 theos
WORKDIR /app
COPY --from=build /workspace/build/install/theos-platform-backend/ ./
USER theos
EXPOSE 8080
ENTRYPOINT ["/app/bin/theos-platform-backend"]
