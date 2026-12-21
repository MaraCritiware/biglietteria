"""Confronta le reti effettive con le coppie previste per il laboratorio."""
import json
import subprocess as sp

pairs = {
    'proxy_app': {'nginx','app_server'}, 'proxy_sso': {'nginx','keycloak'},
    'app_sso': {'app_server','keycloak'}, 'app_db': {'app_server','db_server'},
    'sso_db': {'keycloak','keycloak_db'}, 'vault_db': {'vault_server','db_server'},
    'app_vault': {'app_server','vault_server'}, 'init_vault': {'vault_init','vault_server'},
    'app_ldap': {'app_server','ldap-server'}, 'sso_ldap': {'keycloak','ldap-server'},
    'admin_db': {'pgadmin','db_server'}, 'admin_ldap': {'phpldapadmin','ldap-server'}
}
def run(*args):
    return sp.check_output(['docker',*args],text=True).strip()

ids = run('compose','ps','-q').splitlines()
services = {}
networks = set()
for cid in ids:
    service, nets = run('inspect','-f','{{index .Config.Labels "com.docker.compose.service"}} {{json .NetworkSettings.Networks}}',cid).split(' ',1)
    services[run('inspect','-f','{{.Name}}',cid).lstrip('/')] = service
    networks.update(json.loads(nets))
checked = set()
for net in sorted(networks):
    obj = json.loads(run('network','inspect',net))[0]
    name = obj['Labels'].get('com.docker.compose.network')
    members = {services.get(v['Name'],'unknown') for v in obj['Containers'].values()}
    internal = name not in {'proxy_app','proxy_sso','app_vault','admin_db','admin_ldap'}
    if name in checked or pairs.get(name)!=members or obj['Internal']!=internal:
        raise SystemExit(f'Rete da verificare: {net}')
    checked.add(name)
if checked != set(pairs):
    raise SystemExit('Reti mancanti')
print('OK: 12 reti, appartenenze e flag internal')
