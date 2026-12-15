# Build stage
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

# Run stage
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 app
COPY --from=build /app/target/*.jar app.jar
# Defaults to the demo profile (in-memory H2). docker-compose.yml switches to MySQL.
# Serial GC suits small containers, and fixing it keeps the AOT cache valid wherever the image runs.
ENV SPRING_PROFILES_ACTIVE=demo \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
# Faster startup with a Java 25 AOT cache: unpack the jar, start the app once until the
# Spring context is ready, and record the loaded classes in app.aot for later starts.
RUN java -Djarmode=tools -jar app.jar extract --destination extracted && rm app.jar \
    && cd extracted && java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar
WORKDIR /app/extracted
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]
