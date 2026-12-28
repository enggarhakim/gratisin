"""Mengumpulkan semua sumber promo menjadi satu berkas yang dibaca aplikasi.

Pakai: python3 tools/collect.py <folder data>. Folder itu berisi hasil sebelumnya (kalau ada)
dan akan diisi feed.json, state.json, dan update.json (rilis terbaru untuk pembaruan aplikasi). Sumber dinyalakan atau dimatikan di sources.json.
"""
import concurrent.futures as cf
import http.client, json, os, re, subprocess, sys, time, urllib.parse, urllib.request
import xml.etree.ElementTree as ET
from datetime import datetime, timedelta, timezone

HERE = os.path.dirname(os.path.abspath(__file__))
PARSER = os.path.join(HERE, '..', 'target', 'release', 'examples', 'process')
NOW = int(time.time() * 1000)
HOUR = 3_600_000
# Sumber yang gagal lebih lama dari ini tidak ditampilkan lagi, karena promonya mungkin sudah berakhir.
KEEP = 48 * HOUR

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None

def request(url, data=None):
    return urllib.request.Request(url, data=data, headers={'User-Agent': 'Gratisin collector'})

def get(url):
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request(url), timeout=25) as r:
                return r.read(8_000_000).decode('utf-8')
        except OSError:
            if attempt == 2:
                raise
            time.sleep(3 * (attempt + 1))

def parse(op, text):
    r = subprocess.run([PARSER, str(op)], input=text, capture_output=True, text=True)
    if r.returncode:
        raise ValueError('format tidak dikenali')
    return r.stdout

def landing(url):
    """Halaman yang dibuka tautan GamerPower. '' kalau tautannya tidak menuju ke mana pun, None kalau belum bisa dicek."""
    opener = urllib.request.build_opener(NoRedirect)
    for _ in range(4):
        if not url.startswith('https://www.gamerpower.com/'):
            break
        try:
            opener.open(request(url), timeout=15).close()
            return ''
        except urllib.error.HTTPError as e:
            target = e.headers.get('Location') if 300 <= e.code < 400 else None
            if not target:
                return None
            url = re.sub('^http://', 'https://', urllib.parse.urljoin(url, target))
        except OSError:
            return None
    return url if url.startswith('https://') and not url.startswith('https://www.gamerpower.com/') else None

def gamerpower(state):
    items = json.loads(parse(0, get('https://www.gamerpower.com/api/giveaways')))
    known = state.get('links', {})
    urls = {i['open_giveaway_url'] for i in items}
    links = {u: known[u] for u in urls if u in known}
    missing = [u for u in urls if u not in known]
    with cf.ThreadPoolExecutor(8) as pool:
        found = dict(zip(missing, pool.map(landing, missing)))
    links.update({u: t for u, t in found.items() if t})
    state['links'] = links
    # Tautan yang berhenti di GamerPower bukan promo, misalnya iklan aplikasi GamerPower sendiri.
    items = [i for i in items if found.get(i['open_giveaway_url']) != '']
    for i in items:
        if i['open_giveaway_url'] in links:
            i['link'] = links[i['open_giveaway_url']]
        for key in ('users', 'gamerpower_url', 'open_giveaway', 'published_date', 'status'):
            i.pop(key, None)
    return items

def when(text):
    return datetime.fromisoformat(text.replace('Z', '+00:00'))

def epic(state):
    data = json.loads(get('https://store-site-backend-static.ak.epicgames.com/freeGamesPromotions?locale=en-US&country=US&allowCountries=US'))
    now, items, soon = datetime.now(timezone.utc), [], []
    for e in data['data']['Catalog']['searchStore']['elements']:
        promo = e.get('promotions') or {}
        def free(kind):
            for group in promo.get(kind) or []:
                for o in group['promotionalOffers']:
                    if o['discountSetting']['discountPercentage'] == 0 and o.get('endDate') and when(o['endDate']) > now:
                        yield o
        images = {k['type']: k['url'] for k in e.get('keyImages') or []}
        image = images.get('OfferImageWide') or images.get('DieselStoreFrontWide') or images.get('OfferImageTall') or ''
        pages = [m['pageSlug'] for key in (e.get('offerMappings'), (e.get('catalogNs') or {}).get('mappings')) for m in key or []]
        slug = next((s for s in pages + [e.get('productSlug') or ''] if re.fullmatch(r'[\w-]+(/home)?', s)), None)
        slug = slug.replace('/home', '') if slug else None
        url = 'https://store.epicgames.com/p/' + slug if slug else 'https://store.epicgames.com/free-games'
        price = (e.get('price') or {}).get('totalPrice') or {}
        for o in free('promotionalOffers'):
            if when(o['startDate']) <= now:
                cents = price.get('originalPrice') or 0
                items.append({'id': 'epic-' + e['id'], 'title': e['title'], 'type': 'Game', 'platforms': 'PC, Epic Games Store',
                    'image': image, 'worth': f'${cents / 100:.2f}' if cents and price.get('currencyCode') == 'USD' else 'N/A',
                    'description': (e.get('description') or '')[:800], 'end_date': o['endDate'][:10], 'ends': o['endDate'],
                    'open_giveaway_url': url, 'link': url})
                break
        for o in free('upcomingPromotionalOffers'):
            soon.append({'title': e['title'], 'start': o['startDate'], 'end': o['endDate'], 'image': image})
            break
    state['upcoming'] = sorted(soon, key=lambda s: s['start'])
    return items

def appsales(state):
    return json.loads(parse(1, get('https://www.app-sales.net/nowfree/')))

def cheapcharts(state):
    page = get('https://www.cheapcharts.com/us/itunes/apps/currently-free')
    apps = json.loads(parse(3, get('https://itunes.apple.com/lookup?id=' + parse(2, page) + '&country=id')))
    prices = json.loads(parse(5, page))
    for a in apps:
        if a['id'][4:] in prices:
            a['worth'] = prices[a['id'][4:]]
    return apps

def lootscraper(state):
    """Umpan komunitas. Hanya tautan yang langsung membuka toko yang dipakai."""
    atom = '{http://www.w3.org/2005/Atom}'
    stores = {'store.steampowered.com': 'PC, Steam', 'store.epicgames.com': 'PC, Epic Games Store', 'www.gog.com': 'PC, GOG'}
    items = []
    for e in ET.fromstring(get('https://feed.eikowagenknecht.com/lootscraper.xml')).iter(atom + 'entry'):
        link = e.find(atom + 'link')
        url = link.get('href') if link is not None else ''
        platforms = stores.get(urllib.parse.urlsplit(url).hostname)
        title = re.sub(r'^[^)]*\) - ', '', e.findtext(atom + 'title') or '')
        if platforms and title and url.startswith('https://'):
            items.append({'id': 'loot-' + str(abs(hash_text(url))), 'title': title, 'type': 'Game', 'platforms': platforms,
                'worth': 'N/A', 'description': '', 'open_giveaway_url': url, 'link': url})
    return items

def expired(item):
    """Promo Epic punya jam berakhir yang pasti. Yang lain hanya tanggal, jadi ditunggu sampai hari itu lewat di semua zona waktu."""
    now = datetime.now(timezone.utc)
    if item.get('ends'):
        return when(item['ends']) <= now
    try:
        day = datetime.strptime((item.get('end_date') or '')[:10], '%Y-%m-%d').replace(tzinfo=timezone.utc)
    except ValueError:
        return False
    return day + timedelta(hours=36) <= now

def reachable(url):
    """False hanya kalau halamannya pasti sudah tidak ada. None kalau situsnya menolak robot atau sedang bermasalah."""
    try:
        with urllib.request.urlopen(request(url), timeout=15) as r:
            a, b = urllib.parse.urlsplit(url), urllib.parse.urlsplit(r.geturl())
            # Steam mengalihkan produk yang sudah dihapus ke halaman depan.
            return not (a.hostname == 'store.steampowered.com' and a.path.strip('/') and b.hostname == a.hostname and not b.path.strip('/'))
    except urllib.error.HTTPError as e:
        return False if e.code in (404, 410) else None
    except (OSError, ValueError, http.client.HTTPException):
        return None

def broken(items, state, limit=60):
    """Tautan yang mati pada dua pemeriksaan berturut-turut. Tiap tautan dicek sekitar 3 jam sekali."""
    # Promo App Store sudah dicek ke Apple setiap kali dikumpulkan.
    urls = {i.get('link') or i['open_giveaway_url'] for i in items if not i['id'].startswith('ios-')}
    known = {u: c for u, c in state.get('checks', {}).items() if u in urls}
    due = [u for u in urls if u not in known or known[u]['dead'] or NOW - known[u]['at'] > 3 * HOUR]
    due = sorted(due, key=lambda u: (-known.get(u, {}).get('dead', 0), known.get(u, {}).get('at', 0), u))[:limit]
    with cf.ThreadPoolExecutor(8) as pool:
        result = dict(zip(due, pool.map(reachable, due)))
    gone = [u for u, ok in result.items() if ok is False]
    # Kalau banyak yang tiba-tiba mati, kemungkinan besar jaringannya yang bermasalah.
    fresh = [u for u in gone if not known.get(u, {}).get('dead')]
    if len(fresh) > max(5, len(due) // 3):
        print(f'tautan: {len(fresh)} mati sekaligus, diabaikan')
    else:
        for u, ok in result.items():
            before = known.get(u, {}).get('dead', 0)
            known[u] = {'at': NOW, 'dead': before + 1 if ok is False else 0 if ok else before}
    state['checks'] = known
    print(f'tautan: {len(due)} dicek, {len(gone)} mati')
    return {u for u, c in known.items() if c['dead'] >= 2}

def release():
    """Rilis terbaru yang APK-nya sudah siap. Dibaca aplikasi kalau API GitHub menolak karena terlalu banyak permintaan."""
    repo = os.environ.get('GITHUB_REPOSITORY', 'enggarhakim/gratisin')
    ask = request(f'https://api.github.com/repos/{repo}/releases/latest')
    if os.environ.get('GH_TOKEN'):
        ask.add_header('Authorization', 'Bearer ' + os.environ['GH_TOKEN'])
    with urllib.request.urlopen(ask, timeout=25) as r:
        data = json.load(r)
    files = [{k: a.get(k) for k in ('browser_download_url', 'digest', 'size')} for a in data['assets'] if a['name'].endswith('.apk') and a.get('digest')]
    return {'tag_name': data['tag_name'], 'html_url': data['html_url'], 'assets': files} if files else None

def rate(state):
    raw = json.loads(get('https://open.er-api.com/v6/latest/USD'))
    if raw['base_code'] != 'USD' or raw['rates']['IDR'] <= 0:
        raise ValueError('kurs tidak valid')
    return {'idr': raw['rates']['IDR'], 'asOf': raw['time_last_update_unix']}

def hash_text(text):
    n = 0
    for c in text:
        n = (n * 31 + ord(c)) & 0x7fffffff
    return n

def alert(name, error):
    """Kabari pengembang lewat perantara email yang juga dipakai formulir laporan."""
    with open(os.path.join(HERE, '..', 'src', 'Config.java'), encoding='utf-8') as f:
        relay = re.search(r'RELAY = "([^"]*)"', f.read()).group(1)
    if not relay or os.environ.get('ALERTS') != '1':
        return
    body = {'action': 'report', 'type': 'bug', 'title': f'Sumber {name} bermasalah',
        'text': f'Pengumpul data gagal mengambil {name} tiga kali berturut-turut.\nPenyebab: {error}\n\n'
                'Aplikasi masih menampilkan data terakhir. Catatan lengkapnya ada di https://github.com/'
                + os.environ.get('GITHUB_REPOSITORY', 'enggarhakim/gratisin') + '/actions',
        'version': 'pengumpul data', 'device': 'GitHub Actions'}
    try:
        with urllib.request.urlopen(request(relay, json.dumps(body).encode()), timeout=30) as r:
            print('email:', r.read(200).decode())
    except OSError as e:
        print('email gagal:', e)

def main(folder):
    def load(name):
        try:
            with open(os.path.join(folder, name), encoding='utf-8') as f:
                return json.load(f)
        except (OSError, ValueError):
            return {}
    state = load('state.json')
    saved, status, bad = (state.setdefault(k, {}) for k in ('saved', 'status', 'bad'))
    with open(os.path.join(HERE, 'sources.json'), encoding='utf-8') as f:
        wanted = json.load(f)

    def collect(name, fetch):
        s = status.setdefault(name, {})
        s['tried'] = NOW
        try:
            result = fetch(state)
            mark = hash_text(json.dumps(result, sort_keys=True))
            if s.get('hash') != mark:
                s['changed'] = NOW
            s.update(ok=True, synced=NOW, hash=mark)
            saved[name] = result
            bad[name] = 0
            print(f'{name}: {len(result)}')
        except Exception as e:
            s['ok'] = False
            bad[name] = bad.get(name, 0) + 1
            print(f'{name}: GAGAL {type(e).__name__}: {e}')
            if bad[name] == 3:
                alert(name, f'{type(e).__name__}: {e}')
        return s['ok']

    fetchers = {'GamerPower': gamerpower, 'Epic': epic, 'AppSales': appsales, 'CheapCharts': cheapcharts, 'LootScraper': lootscraper}
    used = []
    for name, fetch in fetchers.items():
        mode = wanted.get(name)
        if mode is True or mode == 'backup' and not status['GamerPower']['ok']:
            collect(name, fetch)
            used.append(name)
        else:
            for table in (saved, status, bad):
                table.pop(name, None)
    collect('ExchangeRate', rate)

    lists = [saved.get(n, []) if NOW - status[n].get('synced', 0) < KEEP else [] for n in used]
    lists = [[i for i in group if not expired(i)] for group in lists]
    dead = broken([i for group in lists for i in group], state)
    lists = [[i for i in group if (i.get('link') or i['open_giveaway_url']) not in dead] for group in lists]
    items = json.loads(parse(4, json.dumps(lists)))
    if not items:
        sys.exit('Tidak ada promo sama sekali, data lama dipertahankan')
    public = {n: {k: v for k, v in s.items() if k != 'hash'} for n, s in status.items()}
    feed = {'v': 1, 'generated': NOW, 'items': items, 'upcoming': state.get('upcoming', []) if 'Epic' in used else [],
        'fx': saved.get('ExchangeRate', {}), 'status': public, 'times': {n: s['synced'] for n, s in public.items() if s.get('synced')},
        'failed': [n for n in used if not status[n]['ok']]}
    files = {'feed.json': feed, 'state.json': state}
    try:
        latest = release()
        if latest:
            files['update.json'] = latest
    except Exception as e:
        print(f'rilis: GAGAL {type(e).__name__}: {e}')
    for name, data in files.items():
        with open(os.path.join(folder, name), 'w', encoding='utf-8') as f:
            json.dump(data, f, ensure_ascii=False, separators=(',', ':'))
    print('promo:', len(items))

if __name__ == '__main__':
    main(sys.argv[1])
