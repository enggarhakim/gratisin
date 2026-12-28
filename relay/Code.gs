/**
 * Perantara Gratisin: mengirim laporan ke email dan menerjemahkan deskripsi.
 * Cara memasang ada di relay/README.md.
 */
const TO = 'enggar.hakim@gmail.com';
const TYPES = { bug: 'Masalah', idea: 'Saran', request: 'Permintaan' };

function doPost(e) {
  try {
    const raw = (e && e.postData && e.postData.contents) || '';
    if (!raw || raw.length > 20000) throw new Error('invalid');
    const data = JSON.parse(raw);
    if (data.action === 'report') {
      report(data);
      return reply({ ok: true });
    }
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
  const email = clean(data.email, 120);
  if (!type || title.length < 5 || text.length < 10) throw new Error('incomplete');
  const cache = CacheService.getScriptCache();
  const once = 'r' + hash(type + title + text);
  if (cache.get(once)) return;
  take('reports', 20, 3600);
  const mail = {
    to: TO,
    name: 'Laporan Gratisin',
    subject: '[Gratisin] ' + type + ': ' + title,
    body: text + '\n\n---\nGratisin ' + clean(data.version, 20) + ' · ' + clean(data.device, 100) +
      '\nEmail pengirim: ' + (email || 'tidak diisi')
  };
  if (/^[^\s@,;<>]+@[^\s@,;<>]+\.[^\s@,;<>]+$/.test(email)) mail.replyTo = email;
  MailApp.sendEmail(mail);
  cache.put(once, '1', 21600);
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

function clean(value, max) {
  return String(value || '').slice(0, max).trim();
}
function hash(text) {
  return Utilities.base64EncodeWebSafe(Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, text, Utilities.Charset.UTF_8));
}
function reply(data) {
  return ContentService.createTextOutput(JSON.stringify(data)).setMimeType(ContentService.MimeType.JSON);
}

/**
 * Jadwal cadangan pengumpul data. GitHub sering melewatkan jadwalnya sendiri, jadi Apps Script ikut memanggilnya.
 * Isi Script Properties GITHUB_TOKEN dulu, lalu jalankan pasangJadwal sekali.
 */
function kumpulkanData() {
  const token = PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN');
  if (!token) throw new Error('GITHUB_TOKEN belum diisi');
  const res = UrlFetchApp.fetch('https://api.github.com/repos/enggarhakim/gratisin/actions/workflows/data.yml/dispatches', {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/vnd.github+json' },
    payload: JSON.stringify({ ref: 'main' }),
    muteHttpExceptions: true
  });
  if (res.getResponseCode() >= 300) throw new Error('GitHub menjawab ' + res.getResponseCode() + ': ' + res.getContentText().slice(0, 200));
}
function pasangJadwal() {
  kumpulkanData();
  ScriptApp.getProjectTriggers().filter(t => t.getHandlerFunction() === 'kumpulkanData').forEach(t => ScriptApp.deleteTrigger(t));
  ScriptApp.newTrigger('kumpulkanData').timeBased().everyMinutes(30).create();
}

/** Jalankan sekali dari editor untuk memberi izin. Satu email percobaan akan masuk. */
function cekPemasangan() {
  MailApp.sendEmail(TO, '[Gratisin] Percobaan', 'Perantara laporan sudah berfungsi.');
  console.log('Terjemahan: ' + LanguageApp.translate('Free game', '', 'id'));
}
