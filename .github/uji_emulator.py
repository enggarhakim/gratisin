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

try:
    # Pengaturan 3.7 disimpan di halaman web dan harus ikut pindah.
    print(adb('install', sys.argv[2]))
    start()
    tap('^Lewati$')
    tap('^Pengaturan$')
    tap('^Tampilan$')
    tap('^Terang$')
    time.sleep(5)
    adb('shell', 'am', 'force-stop', APP)
    print(adb('install', '-r', sys.argv[1]))
    # Tanpa ini pertanyaan izin notifikasi menutupi layar setelah Yang baru ditutup.
    adb('shell', 'pm', 'grant', APP, 'android.permission.POST_NOTIFICATIONS')
    start()
    wait('^Yang baru$')
    tap('^Tutup$')
    time.sleep(2)
    shot('0-pindahan')
    print('--- PINDAHAN', pixel(4, 1200))
    if min(pixel(4, 1200)) < 200:
        sys.exit('Tema terang dari 3.7 tidak ikut pindah')
    adb('uninstall', APP)

    print(adb('install', sys.argv[1]))
    adb('shell', 'pm', 'grant', APP, 'android.permission.POST_NOTIFICATIONS')
    adb('logcat', '-c')
    start()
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
    wait(r'^Lapor & saran$')
    shot('6-pengaturan')
    tap(r'^Tema$')
    for name, change in (('bening', 'besarkan'), ('pekat', 'kecilkan')):
        for _ in range(10 if change == 'besarkan' else 20):
            tap(r'^Transparansi kaca, ' + change + '$')
        shot('6-kaca-' + name)
    tap(r'^Kembalikan ke 50%$')
    tap(r'^Kembali$')
    tap(r'^Huruf$')
    small = wait(r'^Jenis huruf$')[1]
    for _ in range(4):
        tap(r'^Ukuran huruf, besarkan$')
    tap(r'^Ukuran tampilan, besarkan$')
    large = wait(r'^Jenis huruf$')[1]
    shot('6-huruf-besar')
    if large[3] - large[1] <= small[3] - small[1]:
        sys.exit('Ukuran huruf tidak berubah')
    tap(r'^Kembalikan ke 100%$')
    tap(r'^Kembali$')
    tap(r'^Notifikasi$')
    tap(r'^Coba notifikasi')
    time.sleep(3)
    shot('7-notifikasi')
    print('--- NOTIFIKASI', 'Notifikasi berfungsi' in adb('shell', 'dumpsys', 'notification', '--noredact'))
    tap(r'^Penghemat baterai')
    shot('8-baterai')
    print('--- BATERAI', activity())
    adb('shell', 'input', 'keyevent', 'BACK')
    tap(r'^Kembali$')
    tap(r'^Pembaruan$')
    built, code = re.search(r'versionName="([^"]+)" android:versionCode="([^"]+)"', open('AndroidManifest.xml', encoding='utf-8').read()).groups()
    wait(re.escape(f'Versi {built} (build {code})') + '.*Sudah versi terbaru')
    shot('8-pembaruan')
    if any(re.search('halaman rilis', x) for x in texts()):
        sys.exit('Tombol halaman rilis masih ada')
    tap(r'^Kembali$')
    scroll()
    tap('^Versi ' + re.escape(built) + '$')
    wait('^Yang baru$')
    shot('9-yang-baru')
    tap(r'^Tutup$')
    tap(r'^Lisensi$')
    wait(r'^MIT License$')
    tap(r'^Kembali$')
    tap(r'^Sumber data$')
    wait(r'^Tersambung')
    shot('9-sumber')
    print('--- SUMBER\n' + '\n'.join(texts()))
    print('--- JALUR', 'langsung' if 'Feed unavailable' in adb('logcat', '-d') else 'server')
    # Versi buatan yang lebih tua harus menawarkan rilis terbaru lewat dua jalur.
    adb('uninstall', APP)
    print(adb('install', sys.argv[3]))
    start()
    tap('^Lewati$')
    # Versi baru harus dikabarkan lewat notifikasi, juga kalau notifikasi promo tidak dinyalakan.
    # Izinnya ditanyakan sendiri setelah petunjuk ditutup.
    time.sleep(3)
    shot('10-izin-notifikasi')
    if 'permissioncontroller' not in activity().lower():
        sys.exit('Izin notifikasi tidak ditanyakan')
    adb('shell', 'pm', 'grant', APP, 'android.permission.POST_NOTIFICATIONS')
    time.sleep(2)
    # Pertanyaannya bisa tertutup sendiri begitu izinnya diberikan. Tombol kembali lalu akan menutup aplikasinya.
    if 'permissioncontroller' in activity().lower():
        adb('shell', 'input', 'keyevent', 'BACK')
    adb('shell', 'cmd', 'jobscheduler', 'run', '-f', APP, '42')
    for _ in range(20):
        if 'sudah tersedia' in adb('shell', 'dumpsys', 'notification', '--noredact'):
            break
        time.sleep(3)
    else:
        sys.exit('Notifikasi versi baru tidak muncul')
    # Mengetuk notifikasinya harus langsung membuka halaman Pembaruan.
    adb('shell', 'input', 'keyevent', 'HOME')
    adb('shell', 'cmd', 'statusbar', 'expand-notifications')
    time.sleep(3)
    shot('10-notifikasi-versi')
    print('--- PEMBARUAN', tap(r'^Versi .* sudah tersedia'))
    wait(r'^Unduh dari GitHub$')
    shot('10-pembaruan')
    # Jalur pertama: Android meminta izin sekali, lalu unduhannya lanjut sendiri sampai layar pemasangan.
    tap(r'^Perbarui dalam aplikasi$')
    time.sleep(3)
    shot('11-izin')
    print('--- IZIN', activity())
    if 'settings' not in activity().lower():
        sys.exit('Halaman izin memasang aplikasi tidak terbuka')
    adb('shell', 'appops', 'set', APP, 'REQUEST_INSTALL_PACKAGES', 'allow')
    adb('shell', 'input', 'keyevent', 'BACK')
    time.sleep(2)
    if not re.search(APP + '|packageinstaller', activity()):
        start()
    for _ in range(30):
        if 'packageinstaller' in activity().lower():
            break
        time.sleep(2)
    shot('12-pasang')
    print('--- PASANG', activity())
    if 'packageinstaller' not in activity().lower():
        print(texts())
        sys.exit('Layar pemasangan Android tidak muncul')
    adb('shell', 'input', 'keyevent', 'BACK')
    # Jalur kedua: browser ponsel.
    tap(r'^Unduh dari GitHub$')
    time.sleep(6)
    shot('13-github')
    print(activity())
    if APP in activity():
        sys.exit('Browser ponsel tidak terbuka')
finally:
    crashed = report()
if crashed:
    sys.exit('Aplikasi mogok')
