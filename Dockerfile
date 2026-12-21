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
RUN mvn -B package
# NOTA: Abbiamo rimosso "./mvnw" e usato "mvn" al suo posto.

# 2. Fase di Runtime (Runtime Stage)
# Usiamo l'immagine JRE 17 Temurin Alpine
FROM eclipse-temurin:17-jre-alpine@sha256:2b4113ae80e31f103b284dd3bc3e008add670cf8555417b5b289fa1128f2f0a3

# Hardening CIS Docker 4.1 / NIST PS-6: Creazione utente non privilegiato
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copia del file JAR con attribuzione dei permessi all'utente dedicato
COPY --from=build --chown=appuser:appgroup /app/target/*.jar /app/app.jar

# Esecuzione del processo come appuser (non-root)
USER appuser

# Espone la porta e comando di avvio
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]