#!/bin/sh
set -e
umask 077

echo "==> [Vault Init] Controllo disponibilità di Vault..."

KEYS_FILE="/vault/keys/unseal_keys.txt"
mkdir -p /vault/keys

# Attendi che il server Vault risponda via HTTP (status 0=unsealed, 2=sealed)
until vault status >/dev/null 2>&1 || [ $? -eq 2 ]; do
  echo "In attesa che Vault risponda alle chiamate API..."
  sleep 2
done

# 1. Inizializzazione (se non ancora inizializzato)
STATUS_OUTPUT=$(vault status 2>&1 || true)

if echo "$STATUS_OUTPUT" | grep -q "Initialized.*false"; then
  echo "==> [Vault Init] Vault non è inizializzato. Avvio inizializzazione Shamir (1 key share)..."
  if [ -s "$KEYS_FILE" ]; then echo "Chiavi preesistenti, controllare il volume Vault"; exit 1; fi
  vault operator init -key-shares=1 -key-threshold=1 > "$KEYS_FILE"
  echo "==> [Vault Init] Chiavi salvate in $KEYS_FILE"
fi

# Recupera la chiave di unseal e il root token dal file
if [ -f "$KEYS_FILE" ]; then
  UNSEAL_KEY=$(grep "Unseal Key 1:" "$KEYS_FILE" | awk '{print $NF}')
  ROOT_TOKEN=$(grep "Initial Root Token:" "$KEYS_FILE" | awk '{print $NF}')
fi

# Fallback alle variabili d'ambiente se presenti
UNSEAL_KEY="${VAULT_UNSEAL_KEY:-$UNSEAL_KEY}"
ROOT_TOKEN="${VAULT_ROOT_TOKEN:-$ROOT_TOKEN}"

# 2. Unseal (se sigillato)
STATUS_OUTPUT=$(vault status 2>&1 || true)
if echo "$STATUS_OUTPUT" | grep -q "Sealed.*true"; then
  echo "==> [Vault Init] Vault è sigillato. Esecuzione Unseal..."
  if [ -z "$UNSEAL_KEY" ]; then
    echo "ERRORE: Chiave di unseal non trovata!"
    exit 1
  fi
  vault operator unseal "$UNSEAL_KEY"
  echo "==> [Vault Init] Vault sbloccato con successo."
else
  echo "==> [Vault Init] Vault è già sbloccato (Sealed: false)."
fi

export VAULT_TOKEN="$ROOT_TOKEN"
if [ -z "$VAULT_TOKEN" ]; then
  echo "ERRORE: Root Token non trovato per configurare i motori!"
  exit 1
fi

echo "==> [Vault Init] Configurazione dei motori crittografici..."

# 3. Abilitazione e popolazione KV v2
vault secrets enable -path=secret kv-v2 2>/dev/null || true

echo "==> [Vault Init] Scrittura dei segreti statici in secret/biglietteria..."
vault kv put secret/biglietteria \
    ldap.url="ldaps://ldap-server:636" \
    ldap.manager-dn="cn=admin,dc=biglietteria,dc=it" \
    spring.ldap.password="${LDAP_ADMIN_PASSWORD:?LDAP_ADMIN_PASSWORD non impostata}" \
    keycloak.client-secret="${KEYCLOAK_CLIENT_SECRET:?KEYCLOAK_CLIENT_SECRET non impostata}" \
    pippo="ciao pippo" \
    keycloak.admin.server-url="https://keycloak:8443" \
    keycloak.admin.realm="biglietteria" \
    keycloak.admin.client-id="biglietteria-admin-cli" \
    keycloak.admin.client-secret="${KEYCLOAK_ADMIN_CLIENT_SECRET:?KEYCLOAK_ADMIN_CLIENT_SECRET non impostata}"

# 4. Abilitazione e configurazione Database Engine
vault secrets enable -path=database database 2>/dev/null || true

vault write database/config/postgres-dyn \
    plugin_name=postgresql-database-plugin \
    allowed_roles="biglietteria-dyn" \
    connection_url="postgresql://{{username}}:{{password}}@db-server:5432/${POSTGRES_DB:-biglietteria_db}?sslmode=verify-full&sslrootcert=/etc/tls/ca.crt" \
    username="${POSTGRES_USER:?POSTGRES_USER non impostata}" \
    password="${POSTGRES_PASSWORD:?POSTGRES_PASSWORD non impostata}"

vault write database/roles/biglietteria-dyn \
    db_name=postgres-dyn \
    creation_statements="CREATE ROLE \"{{name}}\" WITH LOGIN PASSWORD '{{password}}' VALID UNTIL '{{expiration}}'; \
                         GRANT CONNECT ON DATABASE biglietteria_db TO \"{{name}}\"; \
                         GRANT USAGE ON SCHEMA public TO \"{{name}}\"; \
                         GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO \"{{name}}\"; \
                         GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO \"{{name}}\";" \
    default_ttl="12h" \
    max_ttl="24h"

# 5. Creazione della policy ACL di Minimo Privilegio (NIST AC-6)
if [ -f /vault/policies/biglietteria-policy.hcl ]; then
  vault policy write biglietteria-policy /vault/policies/biglietteria-policy.hcl
else
  echo 'path "secret/data/biglietteria" { capabilities = ["read"] }' > /tmp/p.hcl
  echo 'path "database/creds/biglietteria-dyn" { capabilities = ["read"] }' >> /tmp/p.hcl
  vault policy write biglietteria-policy /tmp/p.hcl
fi

# 6. Abilitazione e configurazione AppRole M2M
vault auth enable approle 2>/dev/null || true

vault write auth/approle/role/biglietteria-app \
    token_policies="biglietteria-policy" \
    token_ttl=1h \
    token_max_ttl=4h

# Se forniti da variabile d'ambiente, imposta Role ID e Secret ID personalizzati per allinearli al file .env
if [ -n "$APPROLE_ROLE_ID" ]; then
  vault write auth/approle/role/biglietteria-app/role-id role_id="$APPROLE_ROLE_ID" 2>/dev/null || true
fi

if [ -n "$APPROLE_SECRET_ID" ]; then
  vault write -f auth/approle/role/biglietteria-app/custom-secret-id secret_id="$APPROLE_SECRET_ID" 2>/dev/null || true
fi

echo "==> [Vault Init] Inizializzazione e configurazione completate con successo!"
touch /tmp/vault_ready
echo "==> [Vault Init] Demone di auto-unseal attivo in background..."
while true; do
  sleep 5
  if vault status 2>&1 | grep -q "Sealed.*true"; then
    echo "==> [Vault Init] Vault sigillato rilevato! Esecuzione unseal..."
    vault operator unseal "$UNSEAL_KEY" >/dev/null 2>&1 || true
  fi
done
