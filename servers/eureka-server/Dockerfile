FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src

RUN chmod +x mvnw && ./mvnw -q -DskipTests package && \
	JAR_FILE=$(find target -maxdepth 1 -name "*.jar" ! -name "*original*" | head -n 1) && \
	cp "$JAR_FILE" /app/app.jar

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

COPY --from=build /app/app.jar app.jar

ENTRYPOINT ["java","-jar","app.jar"]
