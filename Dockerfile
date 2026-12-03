# Runs the JavaFX game on a virtual screen and streams it to the browser with noVNC.
# Used by Render (see render.yaml). Open the site and the game appears in the page.

# ---- Build: compile the game and collect its libraries ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pet-pnic/pom.xml .
RUN mvn -q dependency:go-offline
COPY pet-pnic/java ./java
RUN mvn -q -DskipTests compile dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

# ---- Run: virtual display + VNC + browser viewer ----
FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
        xvfb x11vnc novnc websockify libgtk-3-0 libxtst6 libgl1 \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/target/classes ./classes
COPY --from=build /app/target/lib ./lib
COPY deploy/index.html /usr/share/novnc/index.html
COPY deploy/start.sh ./start.sh
RUN chmod +x start.sh
ENV PORT=10000
EXPOSE 10000
CMD ["./start.sh"]
