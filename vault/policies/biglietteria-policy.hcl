# Policy ACL assegnata all'AppRole biglietteria-app (Least Privilege - NIST AC-6)
# Consente all'applicazione di leggere:
# 1. Il segreto statico KV v2 "secret/biglietteria"
# 2. Le credenziali dinamiche PostgreSQL generate al volo da "database/creds/biglietteria-dyn"
# Non concede scrittura, accesso ad altri segreti o privilegi amministrativi.

path "secret/data/biglietteria" {
  capabilities = ["read"]
}

path "database/creds/biglietteria-dyn" {
  capabilities = ["read"]
}
