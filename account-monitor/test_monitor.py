import unittest
from monitor import DAY, analyse


class InactivityTests(unittest.TestCase):
    now = 200 * DAY

    def evaluate(self, old=None, login=0, enabled=True, delay=1, retention=7):
        state = {"at": self.now-delay*DAY, "accounts": {"x": old or {}}}
        _, rows, _ = analyse({"x": enabled}, {"x": login}, state, self.now, retention*DAY, 90)
        return rows[0][-1]

    def test_unknown(self):
        self.assertEqual(self.evaluate(), "STORICO_INSUFFICIENTE")

    def test_recent_login(self):
        self.assertEqual(self.evaluate(login=self.now-DAY), "ATTIVO")

    def test_disabled(self):
        self.assertEqual(self.evaluate(enabled=False), "DISABILITATO")

    def test_exact_threshold(self):
        old = dict(since=self.now-90*DAY, last=self.now-90*DAY, enabled=True)
        self.assertEqual(self.evaluate(old), "DA_RIESAMINARE")
        self.assertEqual(self.evaluate(old, login=self.now), "ATTIVO")

    def test_gap(self):
        old = dict(since=DAY, last=DAY, enabled=True)
        self.assertEqual(self.evaluate(old, delay=8), "STORICO_INSUFFICIENTE")
        self.assertEqual(self.evaluate(old, retention=1), "STORICO_INSUFFICIENTE")

    def test_reenabled(self):
        old = dict(since=DAY, last=DAY, enabled=False)
        self.assertEqual(self.evaluate(old), "STORICO_INSUFFICIENTE")

    def test_history_survives_event_expiry(self):
        old = dict(since=DAY, last=self.now-15*DAY, enabled=True)
        self.assertEqual(self.evaluate(old), "ATTIVO")

    def test_future_event(self):
        with self.assertRaises(ValueError):
            self.evaluate(login=self.now+DAY)
