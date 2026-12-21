#!/bin/sh
set -eu
# L'immagine modifica proprietario e permessi dei file in fase di avvio.
umask 077
dir=/container/service/slapd/assets/certs
for file in ldap.crt ldap.key ca.crt; do
  cp "/etc/tls/$file" "$dir/$file"
done
exec /container/tool/run
