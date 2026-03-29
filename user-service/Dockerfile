# ─── Stage 1: Dependency cache ────────────────────────────────────────
# Copy POMs first — this layer is cached until any POM changes
FROM maven:3.9.6-eclipse-temurin-17 AS deps

WORKDIR /build

# Parent + all module POMs
COPY pom.xml                    .
COPY common/pom.xml             common/pom.xml
COPY user-service/pom.xml       user-service/pom.xml
COPY post-service/pom.xml       post-service/pom.xml

# Download all dependencies offline — huge cache benefit
RUN mvn dependency:go-offline -B --no-transfer-progress

# ─── Stage 2: Build ───────────────────────────────────────────────────
FROM deps AS builder

# Copy source — only invalidates when code actually changes
COPY common/src         common/src
COPY user-service/src   user-service/src

# Build user-service + its dependency (common) — skip tests here, run in CI
# -pl = project list, -am = also make (builds dependencies first)
RUN mvn package -pl user-service -am \
      -o \
      -DskipTests \
      -B \
      --no-transfer-progress

# ─── Stage 3: Runtime (minimal JRE image) ─────────────────────────────
FROM eclipse-temurin:17-jre-alpine AS runtime

# Security: non-root user
RUN addgroup -S blogforge && adduser -S blogforge -G blogforge

WORKDIR /app

# Copy only the fat jar — nothing else from build stages ships
COPY --from=builder /build/user-service/target/user-service-*.jar app.jar

RUN chown blogforge:blogforge app.jar

USER blogforge

EXPOSE 8080

# JVM container-aware flags:
#   UseContainerSupport  → reads cgroup memory limits (not host RAM)
#   MaxRAMPercentage=75  → heap uses 75% of container limit
#   ExitOnOutOfMemoryError → crash fast instead of thrashing
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
