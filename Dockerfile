# Stage 1: build the WAR
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package

# Stage 2: Tomcat 10.1 (Jakarta) on Java 17. Runs as root so it can write to the Railway volume at /data.
FROM tomcat:10.1-jre17-temurin
RUN rm -rf /usr/local/tomcat/webapps/* /usr/local/tomcat/webapps.dist
COPY --from=build /app/target/EventPrints.war /usr/local/tomcat/webapps/ROOT.war
ENV TZ=Asia/Kolkata \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=Asia/Kolkata"
EXPOSE 8080
COPY start.sh /usr/local/tomcat/start.sh
RUN chmod +x /usr/local/tomcat/start.sh
CMD ["/usr/local/tomcat/start.sh"]
