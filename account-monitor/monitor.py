"""Osserva LOGIN riusciti del client biglietteria. Nessuna API di modifica."""
import csv
import json
import os
import ssl
import sys
import time
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path
from urllib import parse, request
from uuid import UUID

DAY = 86400
ROOT = "https://keycloak:8443"
REALM = "biglietteria"
OUT = Path("/reports")


def iso(seconds):
    return datetime.fromtimestamp(seconds, timezone.utc).isoformat() if seconds is not None else ""


class NoRedirect(request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def collect():
    # La CA del laboratorio non ha keyUsage. Usa il profilo TLS client
    # standard con la sola CA locale, verifica della catena e del nome DNS.
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT)
    context.load_verify_locations(cafile="/run/ca.crt")
    http = request.build_opener(request.ProxyHandler({}), NoRedirect(),
        request.HTTPSHandler(context=context))
    data = parse.urlencode(dict(client_id="account-monitor", grant_type="client_credentials",
                                client_secret=Path("/run/client-secret").read_text().strip()))
    with http.open(ROOT + "/realms/" + REALM + "/protocol/openid-connect/token",
                   data.encode(), timeout=15) as response:
        token = json.load(response)["access_token"]

    def get(path):
        url = ROOT + "/admin/realms/" + REALM + "/" + path
        with http.open(request.Request(url, headers={"Authorization": "Bearer " + token}),
                       timeout=15) as response:
            return json.load(response)

    def pages(path, **params):
        offset = 0
        while offset < 100000:
            rows = get(path + "?" + parse.urlencode(dict(params, first=offset, max=100)))
            if not isinstance(rows, list):
                raise ValueError("Formato risposta inatteso")
            if not rows:
                return
            yield from rows
            offset += len(rows)
        raise ValueError("Raccolta incompleta")

    cfg = get("events/config")
    selected = cfg.get("enabledEventTypes") or []
    if not cfg.get("eventsEnabled") or (selected and "LOGIN" not in selected):
        raise ValueError("Eventi LOGIN non disponibili")
    users = {str(UUID(u["id"])): u["enabled"] for u in pages("users")
             if not u.get("serviceAccountClientId") and not u["username"].startswith("service-account-")}
    if not users:
        raise ValueError("Elenco utenti vuoto")
    logins = {}
    for e in pages("events", type="LOGIN", client=REALM):
        uid = e.get("userId")
        if uid in users and e["type"] == "LOGIN" and e.get("clientId") == REALM and not e.get("error"):
            logins[uid] = max(logins.get(uid, 0), e["time"] // 1000)
    return users, logins, int(cfg.get("eventsExpiration") or 0)


def analyse(users, logins, previous, now, retention, days):
    if days < 1:
        raise ValueError("Soglia non valida")
    elapsed = now - previous.get("at", now)
    gap = elapsed < 0 or elapsed > 2 * DAY or (retention > 0 and elapsed >= retention)
    state = {"at": now, "accounts": {}}
    rows = []
    for uid, enabled in sorted(users.items()):
        old = previous.get("accounts", {}).get(uid, {})
        start = now if gap or not old.get("enabled") else old["since"]
        last = max(old.get("last", 0), logins.get(uid, 0))
        if last > now:
            raise ValueError("Evento futuro")
        age = (now - last) // DAY if last else None
        if not enabled:
            result = "DISABILITATO"
        elif last and age < days:
            result = "ATTIVO"
        elif now - start < days * DAY:
            result = "STORICO_INSUFFICIENTE"
        else:
            result = "DA_RIESAMINARE"
        state["accounts"][uid] = dict(enabled=enabled, since=start, last=last)
        rows.append([uid, iso(last or None), age if last else "", iso(start), result])
    return state, rows, gap


def report(mode, now, state, rows, gap, days):
    target = OUT / mode
    target.mkdir(exist_ok=True, mode=0o700)
    for name in ("stato.json", "rapporto.csv"):
        tmp = target / (name + ".tmp")
        with tmp.open("w", newline="", encoding="utf-8") as file:
            if name.endswith("json"):
                json.dump(state, file)
            else:
                writer = csv.writer(file, delimiter=";")
                writer.writerow(["Modalità", "Verifica UTC", "Soglia giorni", "ID", "Ultimo login UTC",
                                 "Giorni dall’accesso", "Osservato da UTC", "Stato"])
                writer.writerows([[mode, iso(now), days, *row] for row in rows])
        tmp.replace(target / name)
    print(json.dumps(dict(mode=mode, utc=iso(now), gap=gap, counts=Counter(r[-1] for r in rows))))


def main(mode):
    os.umask(0o077)
    days = int(os.getenv("INACTIVITY_DAYS", "90"))
    if mode == "demo":
        now = int(time.time())
        users = {"demo-1": True, "demo-2": True, "demo-3": True, "demo-4": False}
        previous = {"at": now-DAY, "accounts": {"demo-2": dict(enabled=True, since=now-120*DAY,
                                                                last=now-100*DAY)}}
        values = analyse(users, {"demo-1": now-DAY}, previous, now, 7*DAY, days)
        report(mode, now, *values, days)
        return
    if mode != "live":
        raise ValueError("Modalità sconosciuta")
    path = OUT / mode / "stato.json"
    while True:
        try:
            previous = json.loads(path.read_text()) if path.exists() else {}
            users, logins, retention = collect()
            now = int(time.time())
            values = analyse(users, logins, previous, now, retention, days)
            report(mode, now, *values, days)
        except Exception as exc:
            print(iso(time.time()), "Raccolta fallita", type(exc).__name__, getattr(exc, "code", ""))
            time.sleep(3600)
        else:
            time.sleep(DAY)


if __name__ == "__main__":
    main(sys.argv[1])
