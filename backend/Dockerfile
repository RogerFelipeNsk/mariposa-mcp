# ---------------------------------------------------------------------------
# Build multi-stage: o JDK completo fica no estagio de build e nao vai para a
# imagem final, que roda apenas com o JRE.
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copiar o pom sozinho primeiro faz o Docker cachear as dependencias:
# mudar codigo nao refaz o download de tudo.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Usuario sem privilegios: nada aqui precisa de root.
RUN addgroup -S mariposa && adduser -S mariposa -G mariposa

COPY --from=build /build/target/*.jar app.jar
RUN chown -R mariposa:mariposa /app
USER mariposa

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
