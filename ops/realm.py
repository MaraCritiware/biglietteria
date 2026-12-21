from keycloak_lab import c, uri, request
from scope_lab import restrict
old=c['redirectUris']
if set(old)-{uri,"https://localhost/*"}:
 raise SystemExit("URI aggiuntivi da esaminare, nessuna modifica")
assert c['attributes'].get('post.logout.redirect.uris')=='https://localhost/'
cfg=request('events/config')
cfg.update(eventsEnabled=True,eventsExpiration=604800,adminEventsEnabled=True,adminEventsDetailsEnabled=False)
request('events/config',cfg,'PUT')
restrict()
