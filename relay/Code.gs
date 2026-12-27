/**
 * Perantara Gratisin: membuat issue GitHub dan menerjemahkan deskripsi.
 * Cara memasang ada di relay/README.md.
 */
const REPO = 'enggarhakim/freegames';
const TYPES = { bug: ['Masalah', 'bug'], idea: ['Saran', 'enhancement'], request: ['Permintaan', 'enhancement'] };

function doPost(e) {
  try {
    const raw = (e && e.postData && e.postData.contents) || '';
    if (!raw || raw.length > 20000) throw new Error('invalid');
    const data = JSON.parse(raw);
    if (data.action === 'report') return reply({ ok: true, url: report(data) });
    if (data.action === 'translate') return reply({ ok: true, text: translate(data.text) });
    throw new Error('unknown action');
  } catch (err) {
    console.error(err);
    return reply({ ok: false, error: 'failed' });
  }
}

function report(data) {
  const type = TYPES[data.type];
  const title = clean(data.title, 100).replace(/\s+/g, ' ');
  const text = clean(data.text, 4000);
  if (!type || title.length < 5 || text.length < 10) throw new Error('incomplete');
  take('reports', 20, 3600);
  const once = 'r' + hash(title + text);
  const cache = CacheService.getScriptCache();
  const known = cache.get(once);
  if (known) return known;
  const token = PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN');
  if (!token) throw new Error('GITHUB_TOKEN is not set');
  const res = UrlFetchApp.fetch('https://api.github.com/repos/' + REPO + '/issues', {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/vnd.github+json' },
    payload: JSON.stringify({
      title: '[' + type[0] + '] ' + title,
      body: text + '\n\n---\nGratisin ' + clean(data.version, 20) + ' · ' + clean(data.device, 100) + '\nDikirim lewat formulir di aplikasi.',
      labels: [type[1]]
    }),
    muteHttpExceptions: true
  });
  if (res.getResponseCode() !== 201) throw new Error('GitHub ' + res.getResponseCode() + ' ' + res.getContentText().slice(0, 300));
  const url = JSON.parse(res.getContentText()).html_url;
  cache.put(once, url, 21600);
  return url;
}

function translate(text) {
  text = String(text || '').slice(0, 5000);
  if (!text.trim()) return '';
  const cache = CacheService.getScriptCache();
  const key = 't' + hash(text);
  const known = cache.get(key);
  if (known) return known;
  take('translations', 300, 3600);
  const result = LanguageApp.translate(text, '', 'id');
  cache.put(key, result, 21600);
  return result;
}

/** Batas pemakaian bersama, karena alamat perantara bisa dibaca dari APK. */
function take(name, max, seconds) {
  const lock = LockService.getScriptLock();
  lock.waitLock(5000);
  try {
    const cache = CacheService.getScriptCache();
    const key = name + Math.floor(Date.now() / 1000 / seconds);
    const used = Number(cache.get(key) || 0);
    if (used >= max) throw new Error('too many ' + name);
    cache.put(key, String(used + 1), seconds);
  } finally {
    lock.releaseLock();
  }
}

/** Sebutan @nama dimatikan supaya laporan tidak mengirim notifikasi ke orang lain. */
function clean(value, max) {
  return String(value || '').slice(0, max).trim().replace(/@/g, '@\u200b').replace(/<!--/g, '&lt;!--');
}
function hash(text) {
  return Utilities.base64EncodeWebSafe(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, text, Utilities.Charset.UTF_8));
}
function reply(data) {
  return ContentService.createTextOutput(JSON.stringify(data)).setMimeType(ContentService.MimeType.JSON);
}

/** Jalankan sekali dari editor untuk memberi izin dan memeriksa token. Tidak membuat issue. */
function cekPemasangan() {
  const token = PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN');
  const res = UrlFetchApp.fetch('https://api.github.com/repos/' + REPO, {
    headers: { Authorization: 'Bearer ' + token }, muteHttpExceptions: true
  });
  console.log('GitHub: ' + res.getResponseCode() + ' (harus 200)');
  console.log('Terjemahan: ' + LanguageApp.translate('Free game', '', 'id'));
}
