# Etapa 1: compila el jar con Maven
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B -q
COPY src ./src
RUN mvn clean package -DskipTests -B -q

# Etapa 2: imagen liviana solo con el JRE
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S creamy && adduser -S creamy -G creamy
COPY --from=build /app/target/*.jar app.jar
USER creamy
EXPOSE 9082
# Limita la memoria de la JVM al contenedor (se puede cambiar con JAVA_OPTS)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
