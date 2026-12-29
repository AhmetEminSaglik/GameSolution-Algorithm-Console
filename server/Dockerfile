# Derleme bagimliliklari ayri katmanda; kod degisince yeniden inmez.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY db.properties .
COPY src src
RUN mvn -q -B package -DskipTests -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/target/game-solution-algorithm.jar app.jar
# Tek thread'lik cozucu: az heap ve SerialGC yeter, olcum GC thread'lerinden etkilenmez.
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xms128m", "-Xmx384m", "-jar", "app.jar"]
