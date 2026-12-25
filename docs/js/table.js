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

export function tableCsv(t) {
  const esc = v => {
    const s = v == null ? '' : String(v);
    return /[",\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
  };
  const lines = [t.headers.map(esc).join(',')];
  for (const r of t.rows) lines.push(r.map(esc).join(','));
  return '\uFEFF' + lines.join('\r\n') + '\r\n';
}
