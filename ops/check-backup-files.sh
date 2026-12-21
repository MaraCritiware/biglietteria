#!/usr/bin/env bash
# Controllo locale, senza scrivere dati decifrati su disco.
set -euo pipefail
folder=$(realpath "${1:?Indicare la directory di backup}")
key=${BACKUP_KEY:-"$HOME/.config/biglietteria/recovery.key"}
cd "$folder"
for name in db_server keycloak_db db_server-roles keycloak_db-roles ldap-0 ldap-1 vault; do
  file="$name.cms"
  if [[ $name == vault && ! -e $file ]]; then
    echo "Vault assente. Copia parziale."
    continue
  fi
  [[ -f $file && ! -L $file ]]
  hash=$(sha256sum "$file")
  grep -Fxq "$hash" SHA256SUMS || { echo "Checksum non valido per $file" >&2; exit 1; }
  decrypt() { openssl cms -decrypt -binary -inform DER -inkey "$key" -in "$file"; }
  case "$name" in
    ldap-*) decrypt | awk '/^dn::? /{found=1} END{exit !found}' ;;
    *-roles) decrypt | awk '/^CREATE ROLE /{found=1} END{exit !found}' ;;
    vault) decrypt | tar -tf - | awk 'NF{found=1} END{exit !found}' ;;
    *) decrypt | pg_restore --file=/dev/null ;;
  esac
  echo "$name OK (checksum, decifratura e formato)"
done
