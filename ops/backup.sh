#!/usr/bin/env bash
# Da eseguire dalla radice. Il destinatario CMS contiene solo la chiave pubblica.
set -euo pipefail
umask 077
base=${BACKUP_DIR:-"$HOME/.local/share/biglietteria/backups"}
cert=${BACKUP_CERT:-"$HOME/.config/biglietteria/recovery.crt"}
test -r "$cert"
folder="$base/$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$folder"
encrypt() {
  openssl cms -encrypt -binary -stream -aes-256-cbc -outform DER -out "$folder/$1.cms" "$cert"
}
for db in db_server keycloak_db; do
  docker compose exec -T "$db" sh -ec 'pg_dump -Fc -U "$POSTGRES_USER" "$POSTGRES_DB"' | encrypt "$db"
  docker compose exec -T "$db" sh -ec 'pg_dumpall --roles-only -U "$POSTGRES_USER"' | encrypt "$db-roles"
done
for n in 0 1; do
  docker compose exec -T ldap-server slapcat -n "$n" | encrypt "ldap-$n"
done
# Per una copia consistente di Vault arrestare prima tutti gli scrittori e il server.
if [[ ${VAULT_OFFLINE:-0} == 1 ]]; then
  id=$(docker compose ps -aq vault_server)
  test "$(docker inspect -f '{{.State.Running}}' "$id")" = false
  docker cp "$id:/vault/data/." - | encrypt vault
fi
(cd "$folder" && sha256sum *.cms > SHA256SUMS)
echo "$folder"
