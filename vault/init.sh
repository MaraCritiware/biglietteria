#!/bin/sh
set -e

echo "Attendo che Vault sia disponibile..."

# Aspetta che Vault risponda
until vault status >/dev/null 2>&1; do
  sleep 1
done

echo "Vault è pronto. Scrivo i segreti statici..."

vault kv put secret/biglietteria \
    ldap.url="ldap://ldap_server:389" \
    ldap.manager-dn="cn=admin,dc=biglietteria,dc=it" \
    spring.ldap.password="ldap_manager_password" \
    keycloak.client-secret="hzg7WbM4YS8xNeIUsLCel9MSXVp6VtWa" \
    pippo="ciao pippo"\
    keycloak.admin.server-url="http://keycloak:8080" \
    keycloak.admin.realm="biglietteria" \
    keycloak.admin.client-id="biglietteria-admin-cli" \
    keycloak.admin.client-secret="zf84nhMDvosPS2iW6dXz3yHCA5TjxW1e"

echo "Segreti statici scritti con successo!"

echo "Configuro il motore database..."

# 1️⃣ ABILITA BACKEND DATABASE (idempotente)
vault secrets enable -path=database database || true

# 2️⃣ CONFIGURAZIONE DEL DATABASE
vault write database/config/postgres-dyn \
    plugin_name=postgresql-database-plugin \
    allowed_roles="biglietteria-dyn" \
    connection_url="postgresql://{{username}}:{{password}}@db_server:5432/biglietteria_db?sslmode=disable" \
    username="dev_user" \
    password="dev_password"

echo "Configurazione database scritta."

# 3️⃣ CREA LA ROLE DINAMICA (CON PERMESSI CORRETTI)
vault write database/roles/biglietteria-dyn \
    db_name=postgres-dyn \
    creation_statements="CREATE ROLE \"{{name}}\" WITH LOGIN PASSWORD '{{password}}' VALID UNTIL '{{expiration}}'; \
                         GRANT CONNECT ON DATABASE biglietteria_db TO \"{{name}}\"; \
                         GRANT USAGE ON SCHEMA public TO \"{{name}}\"; \
                         GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO \"{{name}}\"; \
                         GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO \"{{name}}\";" \
    default_ttl="12h" \
    max_ttl="24h"

echo "Role dinamica creata con successo!"
