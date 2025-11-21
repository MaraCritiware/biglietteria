#!/bin/sh
set -e

echo "Attendo che Vault sia disponibile..."

# Aspetta che Vault risponda
until vault status >/dev/null 2>&1; do
  sleep 1
done

echo "Vault è pronto. Scrivo i segreti..."

vault kv put secret/biglietteria \
    spring.datasource.username="dev_user" \
    spring.datasource.password="dev_password" \
    ldap.url="ldap://ldap_server:389" \
    ldap.manager-dn="cn=admin,dc=biglietteria,dc=it" \
    spring.ldap.password="ldap_manager_password" \
    pippo="ciao pippo"

echo "Segreti scritti con successo!"
