FROM maven:3.9.11-eclipse-temurin-21 AS compilacao
WORKDIR /compilacao
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S painel && adduser -S painel -G painel
WORKDIR /app
COPY --from=compilacao --chown=painel:painel /compilacao/target/painel-financeiro.jar ./painel-financeiro.jar
USER painel
EXPOSE 8000
CMD ["java", "-jar", "/app/painel-financeiro.jar"]

