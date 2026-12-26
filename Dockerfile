# 1. Build the React app
FROM node:24-slim AS web
WORKDIR /web
RUN npm install -g pnpm@12.29.0
COPY web/package.json web/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY web/ ./
RUN pnpm build

# 2. Build the jar, with the React app inside it
FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /api
COPY api/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY api/src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -B -q package -DskipTests

# 3. Run it. Not Alpine: OR-Tools needs glibc
FROM eclipse-temurin:21-jre-jammy
RUN useradd --system pakki
USER pakki
COPY --from=api /api/target/pakki.jar /app.jar
ENV JAVA_TOOL_OPTIONS=-Xmx384m
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
