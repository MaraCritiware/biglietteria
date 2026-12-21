#!/usr/bin/env bash
# Uso: bash ops/restore-check.sh directory-copia
set -euo pipefail
folder=$(realpath "${1:?Indicare la directory di backup}")
key=${BACKUP_KEY:-"$HOME/.config/biglietteria/recovery.key"}
(cd "$folder" && sha256sum -c SHA256SUMS)
decrypt() {
  openssl cms -decrypt -binary -inform DER -inkey "$key" -in "$folder/$1.cms"
}
for db in db_server keycloak_db; do
  image=$(docker inspect -f '{{.Image}}' "$(docker compose ps -q "$db")")
  id=$(docker run -d --rm --network none --tmpfs /var/lib/postgresql/data:rw,size=512m -e POSTGRES_HOST_AUTH_METHOD=trust "$image")
  cleanup() { docker stop -t 2 "$id" >/dev/null; }
  trap cleanup EXIT
  for i in {1..30}; do
    docker exec "$id" pg_isready -h 127.0.0.1 -U postgres >/dev/null && break
    sleep 1
  done
  decrypt "$db" | docker exec -i "$id" pg_restore -U postgres -d postgres --no-owner --no-acl --exit-on-error
  echo "$db restaurato in isolamento"
  if [[ $db == keycloak_db ]]; then
    docker exec "$id" psql -U postgres -Atc 'select count(*) from resource_server_resource;select count(*) from resource_server_policy;' | paste -sd ' ' | awk '{print "Risorse e policy UMA:",$0; if (!$1 || !$2) exit 1}'
  fi
  cleanup
  trap - EXIT
done
