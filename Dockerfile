# Render uses this file to build and start the backend.

# Step 1: build the jar. The tests need no MySQL, but run them on your computer first, because they are slow here.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN sh mvnw -B -DskipTests package

# Step 2: a smaller image with only Java and the jar.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/job-alert-server-*.jar app.jar

# Do not run as root.
RUN useradd --system jobalert
USER jobalert

# These limits keep the app inside Render's free 512 MB of memory.
CMD ["java", "-Xmx200m", "-XX:MaxMetaspaceSize=160m", "-XX:ReservedCodeCacheSize=48m", "-Xss512k", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
