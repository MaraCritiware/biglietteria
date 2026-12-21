#!/usr/bin/env bash
# Usa il JAR già collaudato con Maven sulla macchina di laboratorio.
set -euo pipefail
sed -n '/^FROM eclipse-temurin:17-jre/,$p' Dockerfile |
  sed 's|COPY --from=build --chown=appuser:appgroup /app/target/|COPY --chown=appuser:appgroup |' |
  docker build --pull=false -t biglietteria-app_server:latest -f - target
