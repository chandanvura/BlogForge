# ─── Stage 1: Dependency cache ────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS deps

WORKDIR /build

COPY pom.xml                    .
COPY common/pom.xml             common/pom.xml
COPY user-service/pom.xml       user-service/pom.xml
COPY post-service/pom.xml       post-service/pom.xml

RUN mvn dependency:go-offline -B --no-transfer-progress

# ─── Stage 2: Build ───────────────────────────────────────────────────
FROM deps AS builder

COPY common/src         common/src
COPY post-service/src   post-service/src

RUN mvn package -pl post-service -am \
      -o \
      -DskipTests \
      -B \
      --no-transfer-progress

# ─── Stage 3: Runtime ─────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine AS runtime

RUN addgroup -S blogforge && adduser -S blogforge -G blogforge

WORKDIR /app

COPY --from=builder /build/post-service/target/post-service-*.jar app.jar

RUN chown blogforge:blogforge app.jar

USER blogforge

EXPOSE 8081

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
