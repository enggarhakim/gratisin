"""Memastikan nomor versi dan catatan perubahan sama di semua tempat.

Pakai: python3 tools/check_release.py [tag]   memeriksa, termasuk tag rilis kalau diberikan
       python3 tools/check_release.py --notes  menulis catatan rilis dari CHANGELOG.md
"""
import json, os, re, subprocess, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')

def read(path):
    with open(os.path.join(ROOT, path), encoding='utf-8') as f:
        return f.read()

def plain(text):
    return re.sub(r'\[([^\]]*)\]\([^)]*\)', r'\1', text).replace('**', '').replace('`', '')

version = re.search(r'versionName="([^"]+)"', read('AndroidManifest.xml')).group(1)
log = [(v, re.findall(r'^- (.+)$', body, re.M)) for v, body in re.findall(r'^## (\S+)\n(.*?)(?=^## |\Z)', read('CHANGELOG.md'), re.M | re.S)]

if '--notes' in sys.argv:
    print('\n'.join('- ' + line for line in dict(log)[version]))
    print(f'\n**Unduhan Android 6 ke atas** — Pilih `gratisin-{version}.apk` di bagian **Assets**. '
          'Pengguna 3.7 ke atas bisa membuka **Pengaturan → Pembaruan aplikasi**. '
          'Pengguna 3.6 ke bawah perlu memasang APK ini sendiri, lalu mencopot Gratisin yang lama.')
    sys.exit()

wrong = []
def same(what, a, b):
    if a != b:
        wrong.append(f'{what}: {a!r}, seharusnya {b!r}')

full = version if version.count('.') == 2 else version + '.0'
same('Cargo.toml', re.search(r'^version = "([^"]+)"', read('Cargo.toml'), re.M).group(1), full)
same('Cargo.lock', re.search(r'name = "gratisin"\nversion = "([^"]+)"', read('Cargo.lock')).group(1), full)
same('Versi teratas CHANGELOG.md', log[0][0], version)

script = read('assets/text.js') + '\nprocess.stdout.write(JSON.stringify(RELEASES))'
shown = json.loads(subprocess.run(['node', '-'], input=script, capture_output=True, text=True, check=True).stdout)
same('Daftar versi di halaman Yang baru', [v for v, _ in shown], [v for v, _ in log])
for (v, lines), (_, app) in zip(log, shown):
    same(f'Isi Yang baru {v}', [pair[0] for pair in app], [plain(line) for line in lines])
    if any(len(pair) != 2 or not pair[1].strip() for pair in app):
        wrong.append(f'Yang baru {v}: terjemahan Inggris belum lengkap')

if len(sys.argv) > 1 and not sys.argv[1].endswith('-uji'):
    same('Tag rilis', sys.argv[1], 'v' + full)

if wrong:
    sys.exit('\n'.join('::error::' + w for w in wrong))
print('Versi', version, 'dan catatan perubahannya sama di semua tempat')
