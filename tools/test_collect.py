"""Tes pengumpul data tanpa internet. Pakai: python3 -m unittest discover tools"""
import http.server, json, os, sys, threading, unittest
from datetime import datetime, timedelta, timezone
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import collect

def ago(**kw):
    return datetime.now(timezone.utc) - timedelta(**kw)

class Expiry(unittest.TestCase):
    def test_exact_time(self):
        self.assertTrue(collect.expired({'ends': ago(minutes=1).isoformat()}))
        self.assertFalse(collect.expired({'ends': ago(minutes=-1).isoformat(), 'end_date': '2020-01-01'}))

    def test_day_only(self):
        self.assertTrue(collect.expired({'end_date': '2020-12-30 00:00:00'}))
        self.assertFalse(collect.expired({'end_date': ago().strftime('%Y-%m-%d 23:59:00')}))
        for unknown in ('N/A', '', None, '2026-99-99'):
            self.assertFalse(collect.expired({'end_date': unknown}))

class Links(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        class Site(http.server.BaseHTTPRequestHandler):
            def do_GET(self):
                self.send_response({'/ok': 200, '/gone': 404, '/removed': 410, '/robot': 403, '/down': 503}[self.path])
                self.end_headers()
            def log_message(self, *args):
                pass
        cls.server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Site)
        threading.Thread(target=cls.server.serve_forever, daemon=True).start()
        cls.at = f'http://127.0.0.1:{cls.server.server_port}'

    @classmethod
    def tearDownClass(cls):
        cls.server.shutdown()
        cls.server.server_close()

    def test_only_missing_pages_are_dead(self):
        self.assertEqual([collect.reachable(self.at + p) for p in ('/ok', '/gone', '/removed', '/robot', '/down')], [True, False, False, None, None])

    def item(self, n, path):
        return {'id': f'gp-{n}', 'open_giveaway_url': 'x', 'link': self.at + path}

    def test_dead_twice_is_hidden_and_recovers(self):
        items, state = [self.item(1, '/ok'), self.item(2, '/gone'), self.item(3, '/robot')], {}
        self.assertEqual(collect.broken(items, state), set())
        self.assertEqual(collect.broken(items, state), {self.at + '/gone'})
        with mock.patch.object(collect, 'reachable', return_value=True):
            self.assertEqual(collect.broken(items, state), set())

    def test_sudden_mass_failure_is_ignored(self):
        items = [self.item(n, f'/{n}') for n in range(20)]
        state = {}
        with mock.patch.object(collect, 'reachable', return_value=False):
            collect.broken(items, state)
            self.assertEqual(collect.broken(items, state), set())

    def test_app_store_is_not_contacted(self):
        with mock.patch.object(collect, 'reachable', side_effect=AssertionError):
            collect.broken([{'id': 'ios-1', 'open_giveaway_url': 'https://apps.apple.com/id/app/id1'}], {})

class Landing(unittest.TestCase):
    def test_offer_without_destination_is_dropped(self):
        rows = [{'id': f'gp-{n}', 'open_giveaway_url': f'https://www.gamerpower.com/open/{n}'} for n in range(3)]
        found = {rows[0]['open_giveaway_url']: 'https://a.example/', rows[1]['open_giveaway_url']: '', rows[2]['open_giveaway_url']: None}
        with mock.patch.object(collect, 'get', return_value=''), mock.patch.object(collect, 'parse', return_value=collect.json.dumps(rows)), \
                mock.patch.object(collect, 'landing', side_effect=found.get):
            self.assertEqual([i['id'] for i in collect.gamerpower({})], ['gp-0', 'gp-2'])

class Alert(unittest.TestCase):
    def test_reads_relay_address_from_app(self):
        with mock.patch.dict(os.environ, {'ALERTS': '1'}), mock.patch.object(collect.urllib.request, 'urlopen') as send:
            collect.alert('AppSales', 'OSError: mati')
        sent = send.call_args.args[0]
        self.assertTrue(sent.full_url.startswith('https://script.google.com/macros/s/'))
        self.assertEqual(json.loads(sent.data)['title'], 'Sumber AppSales bermasalah')

if __name__ == '__main__':
    unittest.main()
