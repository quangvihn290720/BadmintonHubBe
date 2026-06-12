FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY badmintonhub-domain/pom.xml badmintonhub-domain/pom.xml
COPY badmintonhub-application/pom.xml badmintonhub-application/pom.xml
COPY badmintonhub-adapter-in-web/pom.xml badmintonhub-adapter-in-web/pom.xml
COPY badmintonhub-adapter-out-persistence/pom.xml badmintonhub-adapter-out-persistence/pom.xml
COPY badmintonhub-adapter-out-redis/pom.xml badmintonhub-adapter-out-redis/pom.xml
COPY badmintonhub-adapter-out-kafka/pom.xml badmintonhub-adapter-out-kafka/pom.xml
COPY badmintonhub-adapter-out-notification/pom.xml badmintonhub-adapter-out-notification/pom.xml
COPY badmintonhub-adapter-in-kafka/pom.xml badmintonhub-adapter-in-kafka/pom.xml
COPY badmintonhub-adapter-security/pom.xml badmintonhub-adapter-security/pom.xml
COPY badmintonhub-bootstrap/pom.xml badmintonhub-bootstrap/pom.xml

RUN chmod +x ./mvnw && ./mvnw -B -pl badmintonhub-bootstrap -am dependency:go-offline

COPY . .

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN ./mvnw -B -pl badmintonhub-bootstrap -am clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN addgroup --system badmintonhub && adduser --system --ingroup badmintonhub badmintonhub
COPY --from=build /workspace/badmintonhub-bootstrap/target/badmintonhub-bootstrap-0.0.1-SNAPSHOT.jar app.jar

USER badmintonhub

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=docker,dev

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
