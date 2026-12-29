"""Memasang APK di emulator dan mencoba alur utamanya. Gagal kalau aplikasi mogok atau alurnya putus."""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

APP = 'id.nggr.gratisin'
os.makedirs('layar', exist_ok=True)

def adb(*args):
    return subprocess.run(['adb', *args], capture_output=True, text=True, timeout=120).stdout

def nodes():
    for _ in range(6):
        adb('shell', 'uiautomator', 'dump', '/sdcard/u.xml')
        try:
            root = ET.fromstring(adb('shell', 'cat', '/sdcard/u.xml'))
        except ET.ParseError:
            time.sleep(2)
            continue
        return [((n.get('text') or n.get('content-desc') or '').strip(), [int(v) for v in re.findall(r'\d+', n.get('bounds'))]) for n in root.iter('node')]
    return []

def texts():
    return [t for t, _ in nodes() if t]

def wait(pattern, seconds=30):
    end = time.time() + seconds
    while True:
        for text, box in nodes():
            if re.search(pattern, text) and box[2] > box[0] and box[3] > box[1]:
                return text, box
        if time.time() > end:
            shot('gagal')
            print(texts())
            sys.exit('Tidak ditemukan di layar: ' + pattern)
        time.sleep(2)

def tap(pattern, seconds=30):
    text, (x1, y1, x2, y2) = wait(pattern, seconds)
    adb('shell', 'input', 'tap', str((x1 + x2) // 2), str((y1 + y2) // 2))
    time.sleep(2)
    return text

def shot(name):
    with open(f'layar/{name}.png', 'wb') as f:
        f.write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True).stdout)

def activity():
    return ' '.join(re.findall(r'ResumedActivity.*', adb('shell', 'dumpsys', 'activity', 'activities')))

def scroll():
    adb('shell', 'input', 'swipe', '500', '1700', '500', '700', '400')
    time.sleep(1)

def page():
    """Teks di halaman web beserta letaknya, tanpa bilah atas milik Gratisin."""
    return [(t, box[1]) for t, box in nodes() if t and box[1] > 350 and box[3] > box[1]][:12]

def report():
    crash = adb('logcat', '-d', '-b', 'crash')
    print('--- CRASH\n' + crash)
    print('--- CATATAN\n' + '\n'.join(re.findall(r'.* Gratisin *: .*', adb('logcat', '-d'))))
    system = adb('logcat', '-d', '-b', 'events,system,main')
    found = [l[:220] for l in system.splitlines() if re.search(r' (am_(kill|proc_died|crash|anr|low_memory)|wm_(finish|pause|stop|destroy|set_resumed|create)\w*|lowmemorykiller)[: ]|RenderProcess|Force stopping|Killing', l)]
    print('--- SISTEM\n' + '\n'.join(found[-60:]))
    return APP in crash

# Layanan sistem masih dimuat ulang tepat setelah emulator menyala.
time.sleep(75)
for _ in range(40):
    if 'VALIDATED' in adb('shell', 'dumpsys', 'connectivity'):
        break
    time.sleep(3)

def pixel(x, y):
    # screencap tanpa -p: 16 bita kepala, lalu RGBA.
    raw = subprocess.run(['adb', 'exec-out', 'screencap'], capture_output=True).stdout
    at = 16 + (y * int.from_bytes(raw[:4], 'little') + x) * 4
    return tuple(raw[at:at + 3])

def start():
    adb('shell', 'am', 'start', '-W', '-n', APP + '/.MainActivity')

SITES = {
    'uji': 'https://uji.test/',
    'itch': 'https://ravenhome.itch.io/liminal-lane',
    'epic': 'https://store.epicgames.com/p/alien-isolation',
    'alienware': 'https://www.alienwarearena.com/ucf/show/2176915/boards/contest-and-giveaways-global/Giveaway/teach-my-little-sister-how-to-drive-exclusive-multiplayer-playtest-key-giveaway',
    'indiegala': 'https://freebies.indiegala.com/exit-limbo-opening',
}
adb('root')
time.sleep(5)
adb('wait-for-device')
print(adb('install', sys.argv[1]))
for name, url in SITES.items():
    for kind in ('lama', 'baru'):
        adb('shell', 'am', 'force-stop', APP)
        adb('shell', f"am start -n {APP}/.BrowserActivity -d '{url}{'?wrap' if kind == 'lama' else ''}'")
        time.sleep(15)
        a = page()
        shot(f'{name}-{kind}-a')
        scroll()
        scroll()
        b = page()
        shot(f'{name}-{kind}-b')
        print('--- BANDING', name, kind, 'BERGERAK' if b and a != b else 'MACET', len(a), len(b), a[:3], b[:3], flush=True)
        if name == 'uji':
            box = [x for t, x in nodes() if t == 'TOMBOL']
            if box:
                adb('shell', 'input', 'tap', str((box[0][0] + box[0][2]) // 2), str((box[0][1] + box[0][3]) // 2))
                time.sleep(2)
            print('--- TOMBOL', kind, box, 'DIKETUK' in texts(), flush=True)
report()
