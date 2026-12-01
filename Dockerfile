FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace
COPY gradlew gradle.properties settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY shared shared
COPY server server
RUN ./gradlew --no-daemon :server:bootJar

FROM eclipse-temurin:17-jre
RUN groupadd --system dom1no && useradd --system --gid dom1no dom1no
COPY --from=build /workspace/server/build/libs/dom1no-server.jar /app/dom1no-server.jar
USER dom1no
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/dom1no-server.jar"]
