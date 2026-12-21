#!/usr/bin/env bash
set -euo pipefail
docker compose ps -a --format '{{.Service}} {{.State}} {{.Health}}'
docker compose logs --tail 100 app_server keycloak nginx vault_init vault_server ldap-server db_server keycloak_db 2>&1 | grep -Ei 'error|fatal|exception|denied|emerg|started |listening on|failed|unable|invalid|unhealthy|permission' | grep -viE 'password|secret|token|unseal|credentials|Authorization:|code=|state=|username|jdbc:|bearer' | cut -c1-195 | tail -23 || true
