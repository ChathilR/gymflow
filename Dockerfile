# Multi-stage build. Used by Vercel (Container Runtime), docker-compose, Render, Railway, Fly.io...

# ---------- Build ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Run ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache tzdata
COPY --from=build /app/target/gymflow-*.jar app.jar

# Vercel sends traffic to port 80 unless a PORT variable is set in the project settings.
# TZ controls "today" for check-ins and reports, e.g. TZ=Asia/Colombo
ENV PORT=80 \
    TZ=UTC \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"

EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s \
  CMD wget -qO- http://127.0.0.1:${PORT}/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
