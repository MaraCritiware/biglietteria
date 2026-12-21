import urllib.request as u,urllib.parse as p,json,subprocess
base='https://localhost:8081'
import ssl,os
context=ssl.create_default_context(cafile=os.path.expanduser(os.getenv("TLS_DIR","~/.config/biglietteria/tls"))+"/ca.crt")
client=u.build_opener(u.ProxyHandler({}),u.HTTPSHandler(context=context))
def request(path,data=None,method=None):
 headers={'Authorization':'Bearer '+token,'Content-Type':'application/json'}
 with client.open(u.Request(base+'/admin/realms/biglietteria/'+path,data=json.dumps(data).encode() if data is not None else None,headers=headers,method=method),timeout=10) as r:
  return json.loads(r.read() or 'null')
def auth():
 raw=subprocess.check_output(['docker','compose','exec','-T','keycloak','sh','-c','printf "%s\\0%s" "$KEYCLOAK_ADMIN" "$KEYCLOAK_ADMIN_PASSWORD"'])
 user,pwd=raw.decode().split('\0',1)
 body=p.urlencode(dict(client_id='admin-cli',grant_type='password',username=user,password=pwd)).encode()
 with client.open(base+'/realms/master/protocol/openid-connect/token',body,timeout=10) as r:return json.load(r)['access_token']
token=auth()
c,=request('clients?clientId=biglietteria')
path='clients/'+c['id']
uri='https://localhost/login/oauth2/code/keycloak'
