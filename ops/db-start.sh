#!/bin/sh
set -eu
umask 077
cp /etc/tls/server/server.key /run/db.key
chown postgres:postgres /run/db.key
chmod 600 /run/db.key
exec docker-entrypoint.sh "$@" \
  -c ssl=on -c ssl_cert_file=/etc/tls/server/server.crt -c ssl_key_file=/run/db.key \
  -c ssl_min_protocol_version=TLSv1.2 -c hba_file=/opt/pg_hba.conf \
  -c password_encryption=scram-sha-256 -c log_connections=on -c log_disconnections=on \
  -c log_min_error_statement=panic -c idle_in_transaction_session_timeout=60s
