import csv
import tempfile
import unittest
from pathlib import Path
from review import SCENARIOS, simulate


class ReviewTests(unittest.TestCase):
    def test_only_confirmed_inactive_is_disabled(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            rows = {r[2]:r for r in simulate(root, 1800000000)}
            self.assertEqual(set(rows), set(SCENARIOS))
            self.assertEqual({k for k,r in rows.items() if not r[-1]},
                             {"demo-inattivo", "demo-gia-disabilitato"})
            self.assertEqual(rows["demo-inattivo"][5], "DISABILITAZIONE_SIMULATA")
            self.assertEqual(rows["demo-inattivo"][4], 100)
            self.assertEqual(rows["demo-periodico"][5], "ATTIVO")
            self.assertEqual(rows["demo-rientrato"][5], "ATTIVO")
            self.assertEqual(rows["demo-admin"][5], "PROTETTO")
            self.assertEqual(rows["demo-mai-entrato"][5], "NESSUN_LOGIN_NOTO")
            with (root / "storico.csv").open() as f:
                records = list(csv.DictReader(f, delimiter=";"))
            self.assertEqual(len({r["Data UTC"] for r in records}), 121)
            self.assertEqual([r["Stato"] for r in records if r["Account"]=="demo-rientrato"][-2:],
                             ["DA_RIESAMINARE","ATTIVO"])
