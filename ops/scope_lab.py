"""Limitare solo lo scope. Usare realm.py per aggiornare anche gli eventi."""
from keycloak_lab import c, path, uri, request, client, p, base, json, u


def check():
    after = request(path)
    if after['fullScopeAllowed'] or after['redirectUris'] != [uri]:
        raise RuntimeError('Scope o callback inatteso')
    if after['attributes'].get('post.logout.redirect.uris') != 'https://localhost/':
        raise RuntimeError('Logout URI inatteso')
    with client.open('https://localhost/oauth2/authorization/keycloak', timeout=15) as page:
        if b'/broker/google/' not in page.read():
            raise RuntimeError('Broker Google assente dalla pagina di login')
    endpoint = base + '/realms/biglietteria'
    secret = request(path + '/client-secret')['value']
    body = p.urlencode(dict(client_id='biglietteria', client_secret=secret,
                            grant_type='client_credentials')).encode()
    with client.open(endpoint + '/protocol/openid-connect/token', body, timeout=10) as res:
        pat = json.load(res)['access_token']
    req = u.Request(endpoint + '/authz/protection/resource_set?max=1',
                    headers={'Authorization': 'Bearer ' + pat})
    with client.open(req, timeout=10) as res:
        if not json.load(res):
            raise RuntimeError('Nessuna risorsa visibile alla Protection API')
    print('Scope limitato, callback e login con opzione Google presenti, Protection API OK')


def inventory():
    return {kind: {item.get("id") or item.get("_id") for item in
                   request(path + '/authz/resource-server/' + kind + '?max=1000')}
            for kind in ('resource', 'policy')}


def update_scope(values):
    current = request(path)
    if current.get('authorizationServicesEnabled') is not True:
        raise RuntimeError('UMA non attiva, aggiornamento interrotto')
    # Keycloak può rimuovere il resource server se il flag è omesso nel PUT.
    current.update(values)
    request(path, current, 'PUT')


def restrict():
    before = inventory()
    if not all(before.values()) or c.get('authorizationServicesEnabled') is not True:
        raise RuntimeError('Verificare configurazione UMA prima di modificare il client')
    roles = {'admin', 'utente_abbonato', 'operatore_botteghino'}
    expected = [('roles', 'realm', roles | {'utente_base', 'uma_authorization'}),
                (path + '/roles', path, roles | {'utente_standard', 'uma_protection'})]
    pending = []
    for source, target, required in expected:
        url = path + '/scope-mappings/' + target
        current = {r['name'] for r in request(url)}
        missing = required - current
        additions = [r for r in request(source) if r['name'] in missing]
        if len(additions) != len(missing) or current - required:
            raise RuntimeError('Ruoli inattesi, controllare le mappature')
        if additions:
            pending.append((url, additions))
    original = {key: c[key] for key in ('fullScopeAllowed', 'redirectUris')}
    if set(c['redirectUris']) - {uri, 'https://localhost/*'}:
        raise RuntimeError('Callback aggiuntivi da esaminare')
    applied = []
    changed = False
    try:
        for url, additions in pending:
            request(url, additions, 'POST')
            applied.append((url, additions))
        if c['fullScopeAllowed'] or c['redirectUris'] != [uri]:
            changed = True
            update_scope(dict(redirectUris=[uri], fullScopeAllowed=False))
        check()
        if inventory() != before:
            raise RuntimeError('Inventario UMA modificato')
        print('Inventario invariato:', {k: len(v) for k,v in before.items()})
    except BaseException:
        if changed:
            update_scope(original)
        for url, additions in reversed(applied):
            request(url, additions, 'DELETE')
        print('Ripristinata configurazione scope precedente')
        raise


if __name__ == '__main__':
    restrict()
