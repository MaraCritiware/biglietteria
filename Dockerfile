# 1. Fase di Compilazione (Build Stage)
FROM eclipse-temurin:17-jdk-alpine AS build

# Imposta la directory di lavoro
WORKDIR /app

# --- CORREZIONE CRITICA: Installa Maven ---
# Installa Maven e le utility Alpine
RUN apk update && apk add maven && apk add bash
# --------------------------------------------

# Copia i file di configurazione e il codice sorgente
COPY pom.xml .
COPY src ./src

# Compila l'applicazione (usando il comando 'mvn' installato)
RUN mvn package -DskipTests
# NOTA: Abbiamo rimosso "./mvnw" e usato "mvn" al suo posto.

# 2. Fase di Runtime (Runtime Stage)
# Usiamo l'immagine JRE 17 Temurin Alpine
FROM eclipse-temurin:17-jre-alpine

# Copia il JAR compilato
COPY --from=build /app/target/*.jar /app/app.jar

# Espone la porta e comando di avvio
EXPOSE 8080
CMD sleep 10 && java -jar /app/app.jar