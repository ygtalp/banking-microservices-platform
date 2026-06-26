FROM eclipse-temurin:17-jre-alpine

# Create non-root user
RUN addgroup -S spring && adduser -S spring -G spring

WORKDIR /app

# Copy JAR file
COPY target/*.jar app.jar

# Create statements directory
RUN mkdir -p /app/statements

# Change ownership to non-root user
RUN chown -R spring:spring /app

# Switch to non-root user
USER spring

EXPOSE 8091

ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=docker"]
