storage "file" {
  path = "/vault/data"
}

listener "tcp" {
  address     = "0.0.0.0:8200"
  tls_disable = 0
  tls_cert_file = "/etc/tls/server/server.crt"
  tls_key_file = "/etc/tls/server/server.key"
  tls_min_version = "tls12"
}

ui = true
disable_mlock = true
