FROM eclipse-temurin:23-jdk

WORKDIR /app

COPY . .

WORKDIR /app/bot
RUN chmod +x ../mvnw && ../mvnw clean package -DskipTests

WORKDIR /app
RUN cp /app/bot/target/*.jar /app/bot.jar

ENTRYPOINT ["java", "-jar", "bot.jar"]
