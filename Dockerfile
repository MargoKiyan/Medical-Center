FROM eclipse-temurin:27-jdk AS build
WORKDIR /workspace
COPY .mvn/wrapper .mvn/wrapper
COPY mvnw pom.xml ./
COPY src/main src/main
RUN chmod +x mvnw && ./mvnw -B -ntp -Pproduction -DskipTests package

FROM eclipse-temurin:27-jre AS runtime
WORKDIR /app
RUN groupadd --system medical && useradd --system --gid medical --no-create-home medical
COPY --from=build --chown=medical:medical /workspace/target/medical-center-0.0.1-SNAPSHOT.jar /app/app.jar
USER medical:medical
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
