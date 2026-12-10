FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY . .
RUN mkdir -p build/classes && javac --release 21 -d build/classes src/fskmgenie/*.java
CMD ["java", "-cp", "build/classes", "fskmgenie.Main", "--web"]
