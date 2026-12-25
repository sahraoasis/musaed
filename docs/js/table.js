import { display } from './sheet.js';
// كشف الجداول في ردود الذكاء الاصطناعي (Markdown أو CSV)
export function detectTable(text) {
  if (!text) return null;
  const md = markdown(text);
  if (md) return md;
  return csv(text);
}

function isRow(line) {
  const s = line.trim();
  if (s.length < 3) return false;
  return s.includes('|');
}

function isSep(line) {
  const s = line.trim();
  if (!s.includes('-')) return false;
  return s.replace(/[|:\-\s]/g, '') === '';
}

function splitRow(line) {
  let s = line.trim();
  if (s.startsWith('|')) s = s.slice(1);
  if (s.endsWith('|')) s = s.slice(0, -1);
  return s.split('|').map(c => c.trim());
}

function markdown(text) {
  const lines = text.split('\n');
  for (let i = 0; i + 1 < lines.length; i++) {
    if (!isRow(lines[i]) || !isSep(lines[i + 1])) continue;
    const headers = splitRow(lines[i]);
    const rows = [];
    let j = i + 2;
    while (j < lines.length && isRow(lines[j]) && !isSep(lines[j])) {
      rows.push(splitRow(lines[j]));
      j++;
    }
    if (!rows.length) continue;
    return { source: 'markdown', headers, rows };
  }
  return null;
}

function parseCsvLine(line) {
  if (!line) return null;
  const s = line.trim();
  if (!s || !s.includes(',')) return null;
  if (s.startsWith('#') || s.startsWith('//')) return null;
  const out = [];
  let cur = '';
  let q = false;
  for (let i = 0; i < s.length; i++) {
    const ch = s[i];
    if (ch === '"') {
      if (q && s[i + 1] === '"') { cur += '"'; i++; }
      else q = !q;
    } else if (ch === ',' && !q) { out.push(cur.trim()); cur = ''; }
    else cur += ch;
  }
  out.push(cur.trim());
  return out.length >= 2 ? out : null;
}

function csv(text) {
  const lines = text.split('\n');
  for (let i = 0; i + 1 < lines.length; i++) {
    const first = parseCsvLine(lines[i]);
    if (!first) continue;
    const rows = [];
    let j = i + 1;
    while (j < lines.length) {
      const r = parseCsvLine(lines[j]);
      if (!r || r.length !== first.length) break;
      rows.push(r);
      j++;
    }
    if (rows.length < 2) continue;
    return { source: 'csv', headers: first, rows };
  }
  return null;
}

export function tableCols(t) {
  let n = t.headers.length;
  for (const r of t.rows) n = Math.max(n, r.length);
  return n;
}

const csvEsc = v => {
  const s = v == null ? '' : String(v);
  return /[",\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
};

/** CSV بقيم محسوبة (المعادلات تتحول لأرقام) + BOM عشان الإكسل يفتح العربي صح. */
export function tableCsv(t) {
  const lines = [];
  if (t.headers && t.headers.length) lines.push(t.headers.map(csvEsc).join(','));
  t.rows.forEach((r, i) => {
    const out = [];
    for (let c = 0; c < r.length; c++) out.push(csvEsc(display(t, i, c)));
    lines.push(out.join(','));
  });
  return '\uFEFF' + lines.join('\r\n') + '\r\n';
}

const BULLET_RE = /^[\u2022\u25CF\u25AA\u2713\u2714\u25A0\u00B7\u2013\u2014\-*]\s*/;
const NUM_RE = /^(\d{1,3}|[\u0660-\u0669]{1,3})[.)-]\s+/;

function isBullet(line) {
  return BULLET_RE.test(line) || NUM_RE.test(line);
}

function cleanLine(line) {
  let s = line.replace(/\*\*/g, '').replace(/__/g, '').replace(/`/g, '');
  while (s.startsWith('#') || s.startsWith('>')) s = s.slice(1).trim();
  s = s.replace(BULLET_RE, '').replace(NUM_RE, '');
  return s.trim();
}

function splitPair(line) {
  const trySplit = (idx, len) => {
    const a = line.slice(0, idx).trim();
    const b = line.slice(idx + len).trim();
    if (a && b && a.length <= 40) return [a, b];
    return null;
  };
  let i = line.indexOf(':');
  if (i < 0) i = line.indexOf('：');
  if (i > 0) { const r = trySplit(i, 1); if (r) return r; }
  for (const sep of [' - ', ' – ', ' = ']) {
    const j = line.indexOf(sep);
    if (j > 0) { const r = trySplit(j, sep.length); if (r) return r; }
  }
  return null;
}

/** يبني جدول من أي رد: نقاط، «عنوان: قيمة»، أو سطور عادية. */
export function tableFromText(text) {
  const all = [], items = [];
  if (text) {
    let fence = false;
    for (const raw of text.split('\n')) {
      const line = raw.trim();
      if (line.startsWith('```')) { fence = !fence; continue; }
      if (fence || !line) continue;
      if (/^\|?[\s:|-]+\|?$/.test(line)) continue;
      const bullet = isBullet(line);
      const c = cleanLine(line);
      if (!c) continue;
      all.push(c);
      if (bullet) items.push(c);
      if (all.length >= 200) break;
    }
  }
  if (!all.length) return { source: 'text', headers: ['المحتوى'], rows: [[(text || '').trim()]] };
  const base = items.length >= 2 ? items : all;
  const withValue = base.filter(l => splitPair(l)).length;
  const twoCols = base.length >= 2 && withValue * 10 >= base.length * 6;
  if (twoCols) {
    return {
      source: 'text',
      headers: ['البند', 'التفاصيل'],
      rows: base.map(l => { const pr = splitPair(l); return pr || [l, '']; })
    };
  }
  return { source: 'text', headers: ['المحتوى'], rows: base.map(l => [l]) };
}

/** الجدول الموجود في الرد، ولو مفيش يبني واحد من نص الرد. */
export function detectOrBuild(text) {
  return detectTable(text) || tableFromText(text);
}
