FROM eclipse-temurin:23-jdk

WORKDIR /app

COPY . .

WORKDIR /app/scrapper
RUN chmod +x ../mvnw && ../mvnw clean package -DskipTests

WORKDIR /app
RUN cp /app/scrapper/target/*.jar /app/scrapper.jar

ENTRYPOINT ["java", "-jar", "scrapper.jar"]
