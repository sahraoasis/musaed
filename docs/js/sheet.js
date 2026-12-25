// مواصفات الشيت: أعمدة محسوبة بمعادلات، صف إجمالي، وقيم للعرض في CSV/Word/PDF.

const TOTAL_WORDS = ['إجمالي', 'اجمالي', 'المجموع', 'مجموع', 'total', 'الإجمالي'];
const DURATION_WORDS = ['ساعات', 'ساعة', 'مدة', 'المدة', 'فارق', 'الفرق', 'تأخير', 'التأخير', 'وقت إضافي', 'الوقت الإضافي'];

export const isDurationHeader = h => DURATION_WORDS.some(w => String(h || '').includes(w));

export const isTotalsRow = row => {
  if (!row) return false;
  for (const c of row) {
    const s = String(c == null ? '' : c).trim().toLowerCase();
    if (!s) continue;
    return TOTAL_WORDS.some(w => s.includes(w));
  }
  return false;
};

export function digits(s) {
  return String(s == null ? '' : s).replace(/[\u0660-\u0669]/g, c => String(c.charCodeAt(0) - 0x0660))
    .replace(/[\u06F0-\u06F9]/g, c => String(c.charCodeAt(0) - 0x06F0));
}

export function num(v) {
  if (v == null) return null;
  const s = digits(String(v).trim()).replace(/[,\u066C\s]/g, '');
  if (!s || !/^-?\d+(\.\d+)?$/.test(s)) return null;
  return parseFloat(s);
}

export function timeFraction(v) {
  if (v == null) return null;
  const s = digits(String(v).trim());
  const m = s.match(/^(\d{1,2}):(\d{2})(?::\d{2})?$/);
  if (!m) return null;
  let h = parseInt(m[1], 10);
  const mi = parseInt(m[2], 10);
  if (h > 23 || mi > 59) return null;
  const low = String(v).toLowerCase();
  if (low.includes('م') && h < 12) h += 12;
  if (low.includes('ص') && h === 12) h = 0;
  return (h * 60 + mi) / 1440;
}

function daysFromCivil(y, m, d) {
  y -= m <= 2 ? 1 : 0;
  const era = Math.floor((y >= 0 ? y : y - 399) / 400);
  const yoe = y - era * 400;
  const doy = Math.floor((153 * (m + (m > 2 ? -3 : 9)) + 2) / 5) + d - 1;
  const doe = yoe * 365 + Math.floor(yoe / 4) - Math.floor(yoe / 100) + doy;
  return era * 146097 + doe - 719468;
}

export function dateSerial(v) {
  if (v == null) return null;
  const s = digits(String(v).trim());
  const m = s.match(/^(\d{4})-(\d{1,2})-(\d{1,2})$/);
  if (!m) return null;
  const y = parseInt(m[1], 10), mo = parseInt(m[2], 10), d = parseInt(m[3], 10);
  if (mo < 1 || mo > 12 || d < 1 || d > 31) return null;
  return daysFromCivil(y, mo, d) - daysFromCivil(1899, 12, 30);
}

export function columnIndex(t, name) {
  const hs = t.headers || [];
  for (let c = 0; c < hs.length; c++) if (String(hs[c] || '').trim() === String(name).trim()) return c;
  return -1;
}

export function specForColumn(t, c) {
  if (!t.headers || c >= t.headers.length) return null;
  const h = String(t.headers[c] || '').trim();
  return (t.formulas || []).find(s => s.column === h) || null;
}

function extractExpr(right) {
  let out = '', started = false, inBracket = false;
  for (const ch of String(right)) {
    const ok = inBracket || '[]()+-*/. '.includes(ch) || (ch >= '0' && ch <= '9');
    if (ok) {
      if (ch === '[') inBracket = true;
      if (ch === ']') inBracket = false;
      if (ch !== ' ') started = true;
      out += ch;
    } else if (started) break;
  }
  out = out.trim();
  return out || null;
}

function parseLine(raw, t) {
  const line = String(raw || '').trim();
  if (!line.includes('=') || !line.includes('[')) return null;
  const low = line.toLowerCase();
  if (!(low.includes('معادلة') || low.includes('formula') || low.includes('محسوب'))) return null;
  const eq = line.indexOf('=');
  let left = line.slice(0, eq).replace(/معادلة|formula|محسوب|:|-|\*/gi, ' ').trim();
  let idx = columnIndex(t, left);
  if (idx < 0) {
    const hs = t.headers || [];
    for (let c = 0; c < hs.length; c++) {
      const h = String(hs[c] || '').trim();
      if (h && (left.includes(h) || h.includes(left))) { idx = c; break; }
    }
  }
  if (idx < 0) return null;
  const expr = extractExpr(line.slice(eq + 1));
  if (!expr || !expr.includes('[')) return null;
  const column = String(t.headers[idx]).trim();
  return { column, expr, duration: isDurationHeader(column) };
}

/** يبني مواصفات الأعمدة المحسوبة من مواصفات الفريق ويعلّم صف الإجمالي. */
function parseParam(raw) {
  const line = String(raw || '').trim();
  if (!line.includes('=')) return null;
  const low = line.toLowerCase();
  if (!(low.includes('ثابت') || low.includes('إعداد') || low.includes('اعداد') || low.includes('constant'))) return null;
  const eq = line.indexOf('=');
  let name = line.slice(0, eq).replace(/ثابت|إعداد|اعداد|constant|:|-|\*/gi, ' ').trim();
  let value = line.slice(eq + 1).trim().split(/\s+/)[0] || '';
  if (!name || !value) return null;
  if (name.length > 40) name = name.slice(0, 40);
  return { name, value };
}

export function paramIndex(t, name) {
  return (t.params || []).findIndex(p => p.name === String(name).trim());
}

const MONEY_WORDS = ['سعر', 'تكلفة', 'التكلفة', 'مبلغ', 'المبلغ', 'راتب', 'الراتب',
  'قيمة', 'القيمة', 'جنيه', 'ريال', 'درهم', 'دينار', 'دولار', 'يورو', 'إجمالي', 'اجمالي',
  'cost', 'price', 'amount', 'total', 'salary', 'egp', 'usd', 'sar', 'aed'];

export const isMoneyHeader = h => MONEY_WORDS.some(w => String(h || '').trim().toLowerCase().includes(w));

/** يشيل علامات الماركداون من أي خانة. */
export function clean(v) {
  let s = String(v == null ? '' : v);
  s = s.replace(/\*\*/g, '').replace(/__/g, '').replace(/`/g, '');
  s = s.replace(/^\s*#{1,6}\s*/gm, '').replace(/^\s*>+\s*/, '');
  s = s.replace(/^\s*[\u2022\u25CF\u25AA\u2713\u2714\u25A0\u00B7\u2013\u2014\-\*]+\s+/, '');
  s = s.replace(/^\s*\(?\d{1,3}[.)]\s+/, '');
  return s.replace(/\s+/g, ' ').trim();
}

export function applySpec(t, spec) {
  if (!t) return t;
  t.headers = (t.headers || []).map(clean);
  t.rows = (t.rows || []).map(r => r.map(v => String(v == null ? '' : v).trim().startsWith('=') ? v : clean(v)));
  t.formulas = [];
  t.params = [];
  t.totalsRow = -1;
  t.rows.forEach((r, i) => { if (t.totalsRow < 0 && isTotalsRow(r)) t.totalsRow = i; });
  if (spec) {
    for (const line of String(spec).split('\n')) {
      const p = parseParam(line);
      if (p) t.params.push(p);
    }
    for (const line of String(spec).split('\n')) {
      const s = parseLine(line, t);
      if (s) t.formulas.push(s);
    }
  }
  const cols = Math.max(1, t.headers ? t.headers.length : 1);
  for (let c = 0; c < cols; c++) {
    const hasFormulaCell = t.rows.some((r, i) => i !== t.totalsRow && String(r[c] == null ? '' : r[c]).trim().startsWith('='));
    if (!hasFormulaCell) continue;
    const header = t.headers && t.headers[c] ? String(t.headers[c]).trim() : 'عمود ' + (c + 1);
    if (t.formulas.some(s => s.column === header)) continue;
    t.formulas.push({ column: header, expr: null, duration: isDurationHeader(header) });
  }
  return t;
}

export function evaluate(t, r, spec) {
  if (!spec || !spec.expr) return null;
  let e = spec.expr;
  let guard = 0;
  while (e.includes('[') && guard++ < 20) {
    const a = e.indexOf('[');
    const b = e.indexOf(']', a);
    if (b < 0) return null;
    const name = e.slice(a + 1, b).trim();
    const ci = columnIndex(t, name);
    let raw;
    if (ci >= 0) raw = String((t.rows[r] || [])[ci] == null ? '' : (t.rows[r] || [])[ci]);
    else {
      const pi = paramIndex(t, name);
      if (pi < 0) return null;
      raw = String(t.params[pi].value);
    }
    let v = timeFraction(raw);
    if (v == null) v = num(raw);
    if (v == null) return null;
    e = e.slice(0, a) + '(' + v + ')' + e.slice(b + 1);
  }
  e = e.replace(/[^0-9+\-*/().]/g, '');
  if (!e) return null;
  let val;
  try {
    val = Function('"use strict";return (' + e + ')')();
  } catch (err) {
    return null;
  }
  if (typeof val !== 'number' || !isFinite(val)) return null;
  return spec.duration ? val * 24 : val;
}

export const fmtNum = d => Math.abs(d - Math.round(d)) < 1e-9 ? String(Math.round(d)) : d.toFixed(2);

export const fmtDuration = hours => {
  const totalMin = Math.round(hours * 60);
  const h = Math.trunc(totalMin / 60);
  const m = Math.abs(totalMin % 60);
  return h + ':' + String(m).padStart(2, '0');
};

/** قيمة الخلية للعرض في CSV/Word/PDF. */
export function display(t, r, c) {
  const raw = String(((t.rows[r] || [])[c]) == null ? '' : (t.rows[r] || [])[c]).trim();
  if (!raw.startsWith('=')) return raw;
  const spec = specForColumn(t, c);
  const v = spec && spec.expr ? evaluate(t, r, spec) : null;
  if (v == null) return '';
  return spec.duration ? fmtDuration(v) : fmtNum(v);
}
