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

def report():
    crash = adb('logcat', '-d', '-b', 'crash')
    print('--- CRASH\n' + crash)
    print('--- WEB\n' + '\n'.join(re.findall(r'.*chromium.*CONSOLE.*', adb('logcat', '-d'))))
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

try:
    print(adb('install', '-r', sys.argv[1]))
    adb('shell', 'pm', 'grant', APP, 'android.permission.POST_NOTIFICATIONS')
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', APP + '/.MainActivity')
    wait('Selamat datang')
    shot('1-petunjuk')
    tap('^Lewati$')
    wait(r'^Diperbarui ', 120)
    shot('2-daftar')
    print('--- DAFTAR\n' + '\n'.join(texts()))
    tap(r'^Steam')
    shot('3-steam')
    print('--- STEAM\n' + '\n'.join(texts()))
    tap(r'Langsung ke Steam')
    time.sleep(12)
    shot('4-detail')
    print('--- DETAIL\n' + '\n'.join(texts()))
    if 'Diterjemahkan otomatis' not in ' '.join(texts()) or 'Relay unavailable' in adb('logcat', '-d'):
        sys.exit('Terjemahan lewat perantara gagal')
    print('--- PERANTARA berfungsi')
    tap(r'^Buka di Steam')
    time.sleep(12)
    shot('5-browser')
    print('--- BROWSER', activity(), '\n' + '\n'.join(texts()[:15]))
    if 'BrowserActivity' not in activity():
        sys.exit('Browser internal tidak terbuka')
    tap(r'^Tutup$')
    tap(r'^Pengaturan$')
    shot('6-pengaturan')
    tap(r'^Notifikasi$')
    tap(r'^Coba notifikasi')
    time.sleep(3)
    shot('7-notifikasi')
    print('--- NOTIFIKASI', 'Notifikasi berfungsi' in adb('shell', 'dumpsys', 'notification', '--noredact'))
    tap(r'^Penghemat baterai')
    shot('8-baterai')
    print('--- BATERAI', activity())
    adb('shell', 'input', 'keyevent', 'BACK')
    tap(r'^Tutup$')
    tap(r'^Pembaruan aplikasi$')
    wait(r'Sudah versi terbaru')
    tap(r'^Tutup$')
    tap(r'^Sumber data$')
    wait(r'Tersambung$')
    shot('9-sumber')
    print('--- SUMBER\n' + '\n'.join(texts()))
    print('--- JALUR', 'langsung' if 'Feed unavailable' in adb('logcat', '-d') else 'server')
    tap(r'^Tutup$')
    tap(r'^Lainnya$')
    built = re.search(r'versionName="([^"]+)"', open('AndroidManifest.xml', encoding='utf-8').read()).group(1)
    tap(r'^Yang baru')
    wait('^Versi ' + re.escape(built) + '$')
    shot('9-yang-baru')
    if len(sys.argv) > 2:
        # Versi buatan yang lebih tua harus menemukan rilis terbaru dan sampai ke layar pemasangan Android.
        adb('uninstall', APP)
        print(adb('install', sys.argv[2]))
        adb('shell', 'appops', 'set', APP, 'REQUEST_INSTALL_PACKAGES', 'allow')
        adb('shell', 'am', 'start', '-W', '-n', APP + '/.MainActivity')
        tap('^Lewati$')
        offered = tap(r'^Versi .* sudah tersedia')
        for _ in range(30):
            if 'packageinstaller' in activity():
                break
            time.sleep(2)
        shot('10-pembaruan')
        print('--- PEMBARUAN', activity())
        if offered.startswith('Versi 3.6 '):
            # Rilis 3.6 masih memakai ID id.freegames.app, jadi Android menolaknya. Berlaku sampai 3.7 dirilis.
            print('--- PEMBARUAN dilewati, rilis terbaru masih memakai ID lama')
        elif 'packageinstaller' not in activity():
            print(texts())
            sys.exit('Layar pemasangan tidak muncul')
finally:
    crashed = report()
if crashed:
    sys.exit('Aplikasi mogok')
