// ربط التطبيق بالمتصفح: ملف واحد مشفّر على GitHub (خاص) + رمز ربط
const PREFIX = 'MSD1.';
const b64 = bytes => btoa(String.fromCharCode(...bytes));
const unb64 = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
const b64url = s => s.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
const unb64url = s => s.replace(/-/g, '+').replace(/_/g, '/') + '==='.slice(0, (4 - s.length % 4) % 4);

export function newSyncKey() {
  const k = new Uint8Array(32);
  crypto.getRandomValues(k);
  return b64(k);
}

export function encodePairing(obj) {
  return PREFIX + b64url(btoa(unescape(encodeURIComponent(JSON.stringify(obj)))));
}

export function decodePairing(code) {
  try {
    if (!code || !code.trim().startsWith(PREFIX)) return null;
    const body = unb64url(code.trim().slice(PREFIX.length));
    return JSON.parse(decodeURIComponent(escape(atob(body))));
  } catch (e) { return null; }
}

async function importKey(keyB64) {
  return crypto.subtle.importKey('raw', unb64(keyB64), { name: 'AES-GCM' }, false, ['encrypt', 'decrypt']);
}

export async function encryptState(state, keyB64) {
  const key = await importKey(keyB64);
  const iv = new Uint8Array(12);
  crypto.getRandomValues(iv);
  const data = new TextEncoder().encode(JSON.stringify(state));
  const ct = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, data);
  return { v: 1, updatedAt: Date.now(), iv: b64(iv), data: b64(new Uint8Array(ct)) };
}

export async function decryptState(file, keyB64) {
  try {
    const key = await importKey(keyB64);
    const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: unb64(file.iv) }, key, unb64(file.data));
    return JSON.parse(new TextDecoder().decode(pt));
  } catch (e) { return null; }
}

function headers(pairing) {
  return {
    Authorization: 'Bearer ' + pairing.t,
    Accept: 'application/vnd.github+json',
    'X-GitHub-Api-Version': '2022-11-28'
  };
}

const apiUrl = p => `https://api.github.com/repos/${p.o}/${p.r}/contents/${p.p}`;

export async function pull(pairing) {
  try {
    const res = await fetch(apiUrl(pairing), { headers: headers(pairing) });
    if (res.status === 404) return { ok: true, file: null, sha: null };
    if (!res.ok) return { ok: false, error: 'GitHub رفض القراءة (HTTP ' + res.status + ')' };
    const j = await res.json();
    const raw = atob((j.content || '').replace(/\n/g, ''));
    const file = JSON.parse(new TextDecoder().decode(unb64(btoa(raw))));
    return { ok: true, file, sha: j.sha };
  } catch (e) {
    return { ok: false, error: 'مش قادر أوصل GitHub — النت أو الرمز' };
  }
}

export async function push(pairing, file, sha) {
  try {
    const body = {
      message: 'musaed sync ' + new Date().toISOString(),
      content: btoa(unescape(encodeURIComponent(JSON.stringify(file))))
    };
    if (sha) body.sha = sha;
    const res = await fetch(apiUrl(pairing), {
      method: 'PUT', headers: { ...headers(pairing), 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    if (!res.ok) {
      const j = await res.json().catch(() => ({}));
      return { ok: false, error: 'فشل الحفظ على GitHub: ' + (j.message || res.status), conflict: res.status === 409 || res.status === 422 };
    }
    const j = await res.json();
    return { ok: true, sha: j.content && j.content.sha };
  } catch (e) {
    return { ok: false, error: 'مش قادر أوصل GitHub' };
  }
}

export function mergeStates(local, remote) {
  if (!remote) return local;
  if (!local) return remote;
  const newer = (local.updatedAt || 0) >= (remote.updatedAt || 0) ? local : remote;
  const older = newer === local ? remote : local;
  const keys = { ...(older.keys || {}) };
  for (const [k, v] of Object.entries(newer.keys || {})) if (v && v.trim()) keys[k] = v;
  const hist = [...(newer.history || []), ...(older.history || [])];
  const seen = new Set();
  const history = hist.filter(h => {
    const id = (h.q || '') + '|' + (h.t || '');
    if (seen.has(id)) return false;
    seen.add(id);
    return true;
  }).sort((a, b) => (b.t || 0) - (a.t || 0)).slice(0, 40);
  return { ...older, ...newer, keys, history };
}
