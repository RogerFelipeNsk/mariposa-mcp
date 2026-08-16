# ---------------------------------------------------------------------------
# Build multi-stage, espelhando o do backend Spring para a comparacao ser justa.
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S mariposa && adduser -S mariposa -G mariposa

# O fast-jar do Quarkus e uma arvore de diretorios, nao um jar unico. Copiar
# lib/ antes do app/ aproveita melhor o cache de camadas do Docker: as
# dependencias mudam bem menos que o nosso codigo.
COPY --from=build /build/target/quarkus-app/lib/ ./lib/
COPY --from=build /build/target/quarkus-app/*.jar ./
COPY --from=build /build/target/quarkus-app/app/ ./app/
COPY --from=build /build/target/quarkus-app/quarkus/ ./quarkus/

RUN chown -R mariposa:mariposa /app
USER mariposa

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/quarkus-run.jar"]
