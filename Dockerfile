FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S netcheck && adduser -S netcheck -G netcheck
COPY --from=build /build/target/netcheck.jar ./
COPY web ./web
USER netcheck
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD wget -q --spider http://127.0.0.1:8080/api/ping || exit 1
CMD ["java", "-XX:MaxRAMPercentage=60", "-jar", "netcheck.jar"]
