#!/bin/sh
set -e

# Questo script viene eseguito dal servizio 'vault_init' dopo che 'vault_server' è avviato.
# VAULT_ADDR e VAULT_TOKEN sono passati come variabili d'ambiente dal docker-compose.yml.

echo "Scrittura dei segreti nel percorso secret/biglietteria"

# Segreti del Database: Allineati per iniettare 'spring.datasource.username'
vault kv put secret/biglietteria \
    spring.datasource.username="dev_user" \
    spring.datasource.password="dev_password"

# Segreti LDAP: Allineati per iniettare 'spring.ldap.password'
vault kv put secret/biglietteria \
    ldap.url="ldap://ldap_server:389" \
    ldap.manager-dn="cn=admin,dc=biglietteria,dc=it" \
    spring.ldap.password="ldap_manager_password"

echo "Segreti Vault scritti con successo."