#!/usr/bin/env bash
# Login separato. Non tocca token o lease della JVM.
set -euo pipefail
probe=$(docker compose exec -T vault_init sh -ec '
  export VAULT_ADDR=https://vault-server:8200 VAULT_CACERT=/etc/tls/ca.crt
  VAULT_TOKEN=$(vault write -field=token auth/approle/login role_id="$APPROLE_ROLE_ID" secret_id="$APPROLE_SECRET_ID")
  export VAULT_TOKEN
  trap "vault token revoke -self >/dev/null" EXIT
  vault read -field=username database/creds/biglietteria-dyn
')
[[ $probe =~ ^[a-zA-Z0-9_-]+$ ]] || exit 1
for i in {1..15}; do
  count=$(printf "SELECT count(*) FROM pg_roles WHERE rolname='%s';\n" "$probe" |
    docker compose exec -T db_server sh -ec 'psql -XAt -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"')
  if [[ $count == 0 ]]; then
    echo "AppRole OK, credenziale temporanea emessa e rimossa dopo revoca del token di prova"
    exit 0
  fi
  sleep 1
done
echo 'Revoca del ruolo non confermata' >&2
exit 1
