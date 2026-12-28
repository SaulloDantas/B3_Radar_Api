# Build com Maven Wrapper + JDK 21
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw mvnw.cmd pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q clean package -DskipTests

# Runtime enxuto e sem privilégios de root
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN groupadd --system --gid 10001 b3radar \
    && useradd --system --uid 10001 --gid b3radar b3radar

COPY --from=build --chown=b3radar:b3radar /app/target/b3-radar-api-*.jar /app/app.jar
USER b3radar
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
