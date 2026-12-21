"""AC-2(3). Simulazione isolata oppure riesame reale di sola lettura."""
import csv
import json
import os
import sys
import time
from collections import Counter
from pathlib import Path
from uuid import UUID

from monitor import DAY, OUT, analyse, collect, iso


def decision(row):
    _, last, _, _, status = row
    if status != "DA_RIESAMINARE":
        return status
    return "VERIFICA_MANUALE" if last else "NESSUN_LOGIN_NOTO"


def live():
    # Non accetta rapporti in ingresso. Usa solo lo stato live e nuove letture API.
    previous = json.loads((OUT / "live/stato.json").read_text())
    users, logins, retention = collect()
    now = int(time.time())
    if not 0 <= now - previous["at"] <= 36 * 3600:
        raise RuntimeError("Ultima raccolta assente, datata o futura")
    days = int(os.environ["INACTIVITY_DAYS"])
    if days < 90:
        raise RuntimeError("Soglia di riesame inferiore a 90 giorni")
    _, rows, gap = analyse(users, logins, previous, now, retention, days)
    if gap:
        raise RuntimeError("Interruzione nella raccolta")
    print(iso(now), dict(Counter(decision(row) for row in rows)))
    for row in rows:
        if decision(row) == "VERIFICA_MANUALE":
            print("Da verificare in console", UUID(row[0]), "ultimo login UTC", row[1])


# Giorni prima della fine della simulazione in cui è avvenuto un LOGIN.
SCENARIOS = {
    "demo-periodico": list(range(119, 0, -14)),
    "demo-inattivo": [114, 100],
    "demo-rientrato": [118, 105, 0],
    "demo-recente": [5],
    "demo-mai-entrato": [],
    "demo-admin": [110],
    "demo-gia-disabilitato": [],
}


def simulate(folder, end):
    os.umask(0o077)
    folder.mkdir(mode=0o700, parents=True, exist_ok=True)
    enabled = {k: k != "demo-gia-disabilitato" for k in SCENARIOS}
    previous = {}
    audit = []
    with (folder / "storico.csv").open("w", newline="", encoding="utf-8") as f:
        out = csv.writer(f, delimiter=";")
        out.writerow(["Fonte", "Data UTC", "Account", "Login riuscito", "Giorni inattività", "Stato"])
        for ago in range(120, -1, -1):
            now = end - ago * DAY
            users = {k:v for k,v in enabled.items() if k != "demo-recente" or ago <= 10}
            logins = {k:now for k in users if ago in SCENARIOS[k]}
            previous, rows, _ = analyse(users, logins, previous, now, 7*DAY, 90)
            for row in rows:
                out.writerow(["SIMULAZIONE", iso(now), row[0], int(row[0] in logins), row[2], row[-1]])
            if ago == 1:
                pending = {r[0] for r in rows if decision(r) == "VERIFICA_MANUALE"}
    # Approvazione fittizia nominativa. Il nuovo accesso prevale sulla decisione di ieri.
    approved = {"demo-inattivo", "demo-rientrato"}
    for row in rows:
        uid = row[0]
        action = decision(row)
        if uid == "demo-admin":
            action = "PROTETTO"
        elif uid in pending & approved and action == "VERIFICA_MANUALE":
            enabled[uid] = False
            action = "DISABILITAZIONE_SIMULATA"
        audit.append(["SIMULAZIONE", iso(end), uid, row[1], row[2], action, int(enabled[uid])])
    with (folder / "esiti.csv").open("w", newline="", encoding="utf-8") as f:
        out = csv.writer(f, delimiter=";")
        out.writerow(["Fonte", "Verifica UTC", "Account", "Ultimo login UTC", "Giorni", "Esito", "Abilitato"])
        out.writerows(audit)
    return audit


if __name__ == "__main__":
    if sys.argv[1:] == ["demo"]:
        for record in simulate(Path(__file__).resolve().parent / "reports/simulazione", int(time.time())):
            print(record[2], record[5])
    elif sys.argv[1:] == ["verifica"]:
        live()
    else:
        sys.exit("Usare demo oppure verifica")
