#!/usr/bin/env bash
# Emette certificati di laboratorio senza salvare chiavi nel repository.
set -euo pipefail
umask 077
root=${TLS_DIR:-"$HOME/.config/biglietteria/tls"}
ca=${LOCAL_CA_DIR:-"$HOME/nginx/certs"}
test ! -e "$root"
mkdir -p "$root"
cp "$ca/ca.crt" "$root/ca.crt"
chmod 644 "$root/ca.crt"
issue() {
  local name=$1 san=$2
  mkdir "$root/$name"
  openssl req -new -newkey rsa:3072 -nodes -subj "/CN=$name" -keyout "$root/$name/server.key" -out "$root/$name/request.csr" 2>/dev/null
  openssl x509 -req -in "$root/$name/request.csr" -CA "$ca/ca.crt" -CAkey "$ca/ca.key" -set_serial "0x$(openssl rand -hex 16)" -days 365 -sha256 -extfile <(printf 'subjectAltName=%s\nbasicConstraints=critical,CA:FALSE\nkeyUsage=critical,digitalSignature,keyEncipherment\nextendedKeyUsage=serverAuth\n' "$san") -out "$root/$name/server.crt"
  openssl verify -CAfile "$root/ca.crt" "$root/$name/server.crt"
  # La directory privata host (0700) rimane fuori dai singoli bind mount.
  chmod 755 "$root/$name"
  chmod 444 "$root/$name/server.crt" "$root/$name/server.key"
}
issue localhost DNS:localhost,IP:127.0.0.1
issue keycloak DNS:keycloak,DNS:localhost,IP:127.0.0.1
issue app-server DNS:app-server
issue vault-server DNS:vault-server,DNS:localhost,IP:127.0.0.1
issue db-server DNS:db-server
issue keycloak-db DNS:keycloak-db
issue ldap-server DNS:ldap-server
keytool -importcert -alias biglietteria -file "$root/ca.crt" -keystore "$root/trust.p12" -storetype PKCS12 -storepass changeit -noprompt
chmod 444 "$root/trust.p12"
