import { PROVIDERS, byId, ask } from './providers.js';
import { runEnsemble, ensembleAvailable, readyProviders, isArtifactRequest } from './ensemble.js';
import { needsClarification, listModels } from './providers.js';
import { wantsImage, promptFor, generate } from './image.js';
import { runCommand } from './commands.js';
import { detectTable, detectOrBuild, tableCsv } from './table.js';
import { applySpec } from './sheet.js';
import { buildXlsx } from './xlsx.js';
import { buildDocx } from './docx.js';
import { buildProject } from './project.js';
import { bestBlock, extractBlocks } from './code.js';
import * as sync from './sync.js';

const LS = 'musaed.state.v1';
const LS_PAIR = 'musaed.pairing.v1';
const $ = id => document.getElementById(id);

function withHelpers(s) {
  s.keys = s.keys || {};
  s.models = s.models || {};
  s.history = s.history || [];
  if (s.ensemble === undefined) s.ensemble = true;
  if (!s.timeoutSec) s.timeoutSec = 120;
  if (!s.defaultProvider) s.defaultProvider = 'gemini';
  s.model = id => (s.models[id] || byId(id).model);
  return s;
}

function loadState() {
  try {
    const raw = localStorage.getItem(LS);
    if (raw) return withHelpers(JSON.parse(raw));
  } catch (e) { }
  return withHelpers({ keys: {}, models: {}, history: [], updatedAt: Date.now() });
}

let state = loadState();
let pairing = null;
try { pairing = JSON.parse(localStorage.getItem(LS_PAIR) || 'null'); } catch (e) { pairing = null; }
let lastSha = null;
let pushTimer = null;
let speaking = false;

const el = {
  input: $('input'), status: $('status'), mic: $('btnMic'), chips: $('chips'),
  providerLine: $('providerLine'), mode: $('btnMode'), card: $('replyCard'),
  reply: $('replyText'), merged: $('mergedNote'), history: $('historyList'),
  toast: $('toast'), settings: $('settingsPanel'), providersBox: $('providersBox')
};

function saveState() {
  state.updatedAt = Date.now();
  const plain = { ...state };
  delete plain.model;
  localStorage.setItem(LS, JSON.stringify(plain));
  schedulePush();
}

function toast(msg, ms = 2600) {
  el.toast.textContent = msg;
  el.toast.classList.remove('hidden');
  clearTimeout(toast._t);
  toast._t = setTimeout(() => el.toast.classList.add('hidden'), ms);
}

function setStatus(s) { el.status.textContent = s; }

// ---------- العرض ----------
function updateChrome() {
  const p = byId(state.defaultProvider);
  const has = !!(state.keys[p.id] || '').trim();
  el.providerLine.textContent = 'المزود: ' + p.label + (has ? '' : ' — مفيش مفتاح');
  el.providerLine.style.color = has ? 'var(--accent)' : 'var(--danger)';
  const on = state.ensemble && ensembleAvailable(state);
  el.mode.textContent = on ? 'مدموج' : 'سريع';
  el.mode.classList.toggle('on', on);
}

/** يحوّل الرد لـHTML: جدول ماركداون يبقى جدول حقيقي RTL، والكود في pre، والباقي فقرات. */
function renderRich(text) {
  const lines = String(text || '').split('\n');
  const out = [];
  let i = 0;
  while (i < lines.length) {
    const line = lines[i];
    // جدول ماركداون
    if (line.trim().includes('|') && i + 1 < lines.length && /^[\s|:-]+$/.test(lines[i + 1].trim()) && lines[i + 1].includes('-')) {
      const head = line.trim().replace(/^\||\|$/g, '').split('|').map(x => x.trim());
      const rows = [];
      let j = i + 2;
      while (j < lines.length && lines[j].includes('|') && lines[j].trim()) {
        rows.push(lines[j].trim().replace(/^\||\|$/g, '').split('|').map(x => x.trim()));
        j++;
      }
      const esc = v => String(v == null ? '' : v).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
      out.push('<table class="md-table"><thead><tr>' + head.map(h => '<th>' + esc(h) + '</th>').join('') + '</tr></thead><tbody>'
        + rows.map(r => '<tr>' + r.map(c => '<td>' + esc(c) + '</td>').join('') + '</tr>').join('') + '</tbody></table>');
      i = j;
      continue;
    }
    // بلوك كود
    if (line.trim().startsWith('```')) {
      const buf = [];
      let j = i + 1;
      while (j < lines.length && !lines[j].trim().startsWith('```')) { buf.push(lines[j]); j++; }
      out.push('<pre class="md-code">' + buf.join('\n').replace(/&/g, '&amp;').replace(/</g, '&lt;') + '</pre>');
      i = j + 1;
      continue;
    }
    if (!line.trim()) { i++; continue; }
    const esc = line.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/`(.+?)`/g, '<code>$1</code>');
    out.push('<p>' + esc + '</p>');
    i++;
  }
  return out.join('');
}

let lastReplyText = '';

function showReply(text, note) {
  lastReplyText = text;
  el.card.classList.remove('hidden');
  el.reply.innerHTML = renderRich(text);
  if (note) { el.merged.textContent = note; el.merged.classList.remove('hidden'); }
  else el.merged.classList.add('hidden');
  const hasCode = extractBlocks(text).length > 0;
  $('btnSaveCode').classList.toggle('hidden', !hasCode);
  $('btnProject').classList.toggle('hidden', !hasCode);
  el.card.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

function finish(q, text, note) {
  showReply(text, note);
  setStatus('جاهز');
  state.history.unshift({ q, a: text, t: Date.now() });
  state.history = state.history.slice(0, 40);
  saveState();
  renderHistory();
  speak(text);
}

function renderHistory() {
  el.history.innerHTML = '';
  if (!state.history.length) {
    const p = document.createElement('p');
    p.className = 'hint';
    p.textContent = 'مفيش أوامر لسه — ابدأ بالمايك أو اكتب سؤالك.';
    el.history.appendChild(p);
    return;
  }
  state.history.slice(0, 10).forEach(item => {
    const d = document.createElement('div');
    d.className = 'h-item';
    const q = document.createElement('div');
    q.className = 'q';
    q.textContent = '«' + item.q + '»';
    const a = document.createElement('div');
    a.className = 'a';
    a.textContent = item.a;
    d.appendChild(q); d.appendChild(a);
    d.onclick = () => showReply(item.a, null);
    el.history.appendChild(d);
  });
}

function renderProviders() {
  el.providersBox.innerHTML = '';
  PROVIDERS.forEach(p => {
    const box = document.createElement('div');
    box.className = 'provider';
    const head = document.createElement('div');
    head.className = 'p-head';
    const radio = document.createElement('input');
    radio.type = 'radio';
    radio.name = 'defprov';
    radio.checked = state.defaultProvider === p.id;
    radio.onchange = () => { state.defaultProvider = p.id; saveState(); updateChrome(); toast('المزود الافتراضي: ' + p.label); };
    const name = document.createElement('span');
    name.className = 'p-name';
    name.textContent = p.label;
    head.appendChild(radio); head.appendChild(name);
    box.appendChild(head);

    const key = document.createElement('input');
    key.type = 'password';
    key.placeholder = 'مفتاح ' + p.label + (state.keys[p.id] ? ' — محفوظ ✓' : '');
    key.value = state.keys[p.id] || '';
    key.onchange = () => { state.keys[p.id] = key.value.trim(); saveState(); updateChrome(); toast('اتحفظ المفتاح'); };
    box.appendChild(key);

    const model = document.createElement('input');
    model.type = 'text';
    model.placeholder = 'الموديل (افتراضي: ' + p.model + ')';
    model.value = state.models[p.id] || '';
    model.onchange = () => { state.models[p.id] = model.value.trim(); saveState(); };
    box.appendChild(model);

    const actions = document.createElement('div');
    actions.className = 'p-actions';
    const testBtn = document.createElement('button');
    testBtn.className = 'btn ghost';
    testBtn.textContent = 'اختبار';
    const link = document.createElement('a');
    link.className = 'btn ghost';
    link.href = p.keyUrl; link.target = '_blank'; link.rel = 'noopener';
    link.textContent = 'مكان المفتاح';
    link.style.textDecoration = 'none';
    const fetchBtn = document.createElement('button');
    fetchBtn.className = 'btn ghost';
    fetchBtn.textContent = 'جيب الموديلات';
    actions.appendChild(testBtn); actions.appendChild(fetchBtn); actions.appendChild(link);
    box.appendChild(actions);

    const st = document.createElement('div');
    st.className = 'p-status';
    box.appendChild(st);

    fetchBtn.onclick = async () => {
      const k = (key.value || state.keys[p.id] || '').trim();
      if (!k) { st.className = 'p-status err'; st.textContent = 'حط المفتاح الأول.'; return; }
      st.className = 'p-status'; st.textContent = 'بجيب الموديلات…';
      const list = await listModels(p.id, k);
      if (!list.length) {
        st.className = 'p-status err';
        st.textContent = 'مش قادر أجيب الموديلات — المفتاح مش متاح له القائمة، أو الصلاحية ناقصة.';
        return;
      }
      st.className = 'p-status ok';
      st.textContent = 'لقيت ' + list.length + ' موديل — اختار واحد.';
      const sel = document.createElement('select');
      sel.className = 'model-select';
      list.forEach(m => {
        const o = document.createElement('option');
        o.value = m; o.textContent = m;
        sel.appendChild(o);
      });
      sel.onchange = () => {
        state.models[p.id] = sel.value;
        model.value = sel.value;
        saveState();
        toast('الموديل: ' + sel.value);
      };
      box.appendChild(sel);
    };

    testBtn.onclick = async () => {
      const k = (key.value || state.keys[p.id] || '').trim();
      if (!k) { st.className = 'p-status err'; st.textContent = 'مفيش مفتاح للاختبار.'; return; }
      st.className = 'p-status'; st.textContent = 'بجرّب…';
      const t0 = Date.now();
      const r = await ask(p.id, k, (model.value || '').trim() || p.model, 'اكتب كلمة: تمام', { timeoutSec: state.timeoutSec });
      const sec = ((Date.now() - t0) / 1000).toFixed(1);
      if (r.ok) { st.className = 'p-status ok'; st.textContent = `شغال ✓ في ${sec} ثانية — ${(r.text || '').slice(0, 60)}`; }
      else { st.className = 'p-status err'; st.textContent = r.error; }
    };
    el.providersBox.appendChild(box);
  });
}

// ---------- الأوامر ----------
async function send(text) {
  const q = (text == null ? el.input.value : text).trim();
  if (!q) { setStatus('اكتب أو قول أمر الأول'); return; }
  el.input.value = '';
  setStatus('بشوف الأمر…');
  stopSpeaking();
  try {
    const cmd = await runCommand(q);
    if (cmd.handled) { finish(q, cmd.text, null); return; }
    const p = byId(state.defaultProvider);
    const key = (state.keys[p.id] || '').trim();
    if (!key) { finish(q, 'مفيش مفتاح لـ ' + p.label + '. افتح الإعدادات وحط المفتاح.', null); return; }
    if (wantsImage(q)) {
      setStatus('بصمم الصورة… ممكن تاخد لحد ٣٠ ثانية');
      const g = await generate(promptFor(q));
      if (!g.ok) { finish(q, g.error, null); return; }
      const url = URL.createObjectURL(g.blob);
      showReply('صورة جاهزة — تقدر تحمّلها أو تفتحها.

![صورة](' + url + ')', null);
      el.reply.innerHTML = '<p>الصورة جاهزة:</p><img class="gen-img" src="' + url + '" alt="صورة">'
        + '<p><a class="btn primary" download="musaed-image.jpg" href="' + url + '">حمّل الصورة</a></p>';
      state.history.unshift({ q, a: '[صورة] ' + q, t: Date.now() });
      state.history = state.history.slice(0, 40);
      saveState();
      renderHistory();
      setStatus('جاهز');
      return;
    }
    const artifact = isArtifactRequest(q);
    if (!artifact && needsClarification(q)) {
      setStatus('بيسأل للتوضيح…');
      const r0 = await ask(p.id, key, state.model(p.id),
        q + '\n\n(لو الطلب مش واضح، اسأل سؤال توضيح واحد قصير بدل ما تخمّن.)',
        { timeoutSec: state.timeoutSec, onStage: setStatus });
      if (r0.ok) finish(q, r0.text, null); else finish(q, r0.error, null);
      return;
    }
    const useEns = ensembleAvailable(state) && (state.ensemble || artifact);
    if (useEns) {
      setStatus('الفريق شغال: مواصفات ← تنفيذ ← فحص');
      const r = await runEnsemble(state, q, setStatus);
      if (r.ok) { lastPlan = r.plan || ''; finish(q, r.text, r.merged ? (r.teamLine || 'فريق: ' + r.used.join(' + ')) : null); }
      else finish(q, r.error, null);
    } else {
      setStatus('بيفكر…');
      const r = await ask(p.id, key, state.model(p.id), q, { timeoutSec: state.timeoutSec, onStage: setStatus });
      if (r.ok) finish(q, r.text, null); else finish(q, r.error, null);
    }
  } catch (e) {
    finish(q, 'حصل خطأ غير متوقع: ' + (e && e.message ? e.message : e), null);
  }
}

// ---------- الصوت ----------
let rec = null, recActive = false;
const SR = window.SpeechRecognition || window.webkitSpeechRecognition;

function startRec() {
  if (!SR) { toast('المتصفح ده مش بيدعم الإدخال الصوتي — استخدم Chrome أو Edge'); return; }
  if (recActive) { try { rec.stop(); } catch (e) { } return; }
  rec = new SR();
  rec.lang = 'ar-EG';
  rec.interimResults = true;
  rec.maxAlternatives = 1;
  let finalText = '';
  rec.onstart = () => { recActive = true; el.mic.classList.add('listening'); setStatus('بيسمع… اتكلم'); };
  rec.onresult = e => {
    let txt = '';
    for (let i = 0; i < e.results.length; i++) txt += e.results[i][0].transcript;
    el.input.value = txt;
    if (e.results[e.results.length - 1].isFinal) finalText = txt;
  };
  rec.onerror = e => {
    setStatus(e.error === 'not-allowed' ? 'إذن المايك مرفوض' : 'مش قادر أسمع — جرب تاني');
  };
  rec.onend = () => {
    recActive = false;
    el.mic.classList.remove('listening');
    if (finalText.trim()) send(finalText.trim());
    else setStatus('اضغط واتكلم');
  };
  try { rec.start(); } catch (e) { toast('مش قادر أبدأ التسجيل'); }
}

function pickArabicVoice() {
  const vs = speechSynthesis.getVoices ? speechSynthesis.getVoices() : [];
  return vs.find(v => (v.lang || '').toLowerCase().startsWith('ar')) || null;
}

function speak(text) {
  if (!text || !window.speechSynthesis) return;
  try {
    const u = new SpeechSynthesisUtterance(text.slice(0, 600));
    u.lang = 'ar-EG';
    const v = pickArabicVoice();
    if (v) u.voice = v;
    speechSynthesis.speak(u);
  } catch (e) { }
}

function stopSpeaking() {
  try { if (window.speechSynthesis) speechSynthesis.cancel(); } catch (e) { }
}

// ---------- الملفات ----------
function bytesToBlob(bytes, mime) {
  return new Blob([bytes], { type: mime });
}

async function saveAs(bytes, filename, mime) {
  try {
    const file = new File([bytes], filename, { type: mime });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      await navigator.share({ files: [file], title: filename });
      toast('اتفتحت المشاركة');
      return;
    }
  } catch (e) { /* يكمل للتنزيل */ }
  const url = URL.createObjectURL(bytesToBlob(bytes, mime));
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
  toast('اتحفظ: ' + filename);
}

function stamp() {
  const d = new Date();
  const p = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}${p(d.getMonth() + 1)}${p(d.getDate())}-${p(d.getHours())}${p(d.getMinutes())}`;
}

let lastPlan = '';

function openSaveMenu() {
  const text = lastReplyText || '';
  if (!text.trim()) { toast('مفيش رد'); return; }
  const found = detectTable(text);
  const table = found || detectOrBuild(text);
  applySpec(table, lastPlan);
  const items = [];
  if (found) {
    items.push(['Excel (xlsx)', () => saveAs(buildXlsx(table, lastPlan), `musaed-table-${stamp()}.xlsx`, 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet')]);
    items.push(['CSV', () => saveAs(new TextEncoder().encode(tableCsv(table)), `musaed-table-${stamp()}.csv`, 'text/csv')]);
    items.push(['Word (docx)', () => saveAs(buildDocx('مساعدي', text, table), `musaed-doc-${stamp()}.docx`, 'application/vnd.openxmlformats-officedocument.wordprocessingml.document')]);
  }
  items.push(['PDF (طباعة → حفظ كـPDF)', () => printText(text)]);
  items.push(['TXT', () => saveAs(new TextEncoder().encode(text), `musaed-doc-${stamp()}.txt`, 'text/plain')]);

  const menu = document.createElement('div');
  menu.className = 'panel';
  const inner = document.createElement('div');
  inner.className = 'panel-inner';
  const h = document.createElement('div');
  h.className = 'panel-head';
  h.innerHTML = '<h2>' + (found ? 'احفظ الجدول كملف' : 'احفظ الرد كملف') + '</h2>';
  const close = document.createElement('button');
  close.className = 'icon-btn';
  close.textContent = '✕';
  close.onclick = () => menu.remove();
  h.appendChild(close);
  inner.appendChild(h);
  items.forEach(([label, fn]) => {
    const b = document.createElement('button');
    b.className = 'btn';
    b.style.display = 'block';
    b.style.width = '100%';
    b.style.marginTop = '8px';
    b.textContent = label;
    b.onclick = () => { menu.remove(); fn(); };
    inner.appendChild(b);
  });
  menu.appendChild(inner);
  document.body.appendChild(menu);
}

function printText(text) {
  const w = window.open('', '_blank');
  if (!w) { toast('المتصفح منع فتح نافذة الطباعة'); return; }
  w.document.write(`<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>مساعدي</title>
  <style>body{font-family:"Segoe UI",Tahoma,Arial,sans-serif;padding:28px;line-height:1.9;white-space:pre-wrap}
  h1{font-size:18px}</style></head><body><h1>مساعدي</h1><div>${text.replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' }[c]))}</div></body></html>`);
  w.document.close();
  setTimeout(() => w.print(), 400);
}

function saveCode() {
  const text = lastReplyText || '';
  const b = bestBlock(text);
  if (!b) { toast('مفيش كود في الرد'); return; }
  saveAs(new TextEncoder().encode(b.code), `musaed-code-${stamp()}.${b.ext}`, 'text/plain');
}

function exportProject() {
  const text = lastReplyText || '';
  if (!extractBlocks(text).length) { toast('مفيش كود في الرد ده'); return; }
  const p = buildProject(text);
  saveAs(p.bytes, `musaed-project-${stamp()}.zip`, 'application/zip');
}

// ---------- المزامنة ----------
function setSyncStatus(msg, ok) {
  const s = $('syncStatus');
  s.textContent = msg;
  s.style.color = ok ? 'var(--accent)' : 'var(--dim)';
}

function schedulePush() {
  if (!pairing) return;
  clearTimeout(pushTimer);
  pushTimer = setTimeout(() => doPush(), 1500);
}

async function doPull() {
  if (!pairing) return;
  setSyncStatus('بجيب آخر نسخة من حسابك…');
  const r = await sync.pull(pairing);
  if (!r.ok) { setSyncStatus(r.error, false); return; }
  if (!r.file) { setSyncStatus('مفيش ملف مزامنة لسه — هيتعمل أول حفظ.', true); return; }
  lastSha = r.sha;
  const remote = await sync.decryptState(r.file, pairing.k);
  if (!remote) { setSyncStatus('مش قادر أفك تشفير الملف — الرمز غلط؟', false); return; }
  state = withHelpers(sync.mergeStates({ ...state, model: undefined }, remote));
  localStorage.setItem(LS, JSON.stringify({ ...state, model: undefined }));
  renderHistory(); updateChrome(); renderProviders(); renderFiles();
  setSyncStatus('متزامن ✓ آخر تحديث: ' + new Date(r.file.updatedAt || Date.now()).toLocaleTimeString('ar-EG'), true);
}

async function doPush() {
  if (!pairing) return;
  const payload = { ...state };
  delete payload.model;
  const file = await sync.encryptState(payload, pairing.k);
  const r = await sync.push(pairing, file, lastSha);
  if (r.ok) {
    lastSha = r.sha;
    setSyncStatus('اتحفظ على حسابك ✓ ' + new Date().toLocaleTimeString('ar-EG'), true);
    return;
  }
  if (r.conflict) {
    const pull = await sync.pull(pairing);
    if (pull.ok && pull.file) {
      lastSha = pull.sha;
      const remote = await sync.decryptState(pull.file, pairing.k);
      if (remote) {
        state = withHelpers(sync.mergeStates({ ...state, model: undefined }, remote));
        const merged = await sync.encryptState((({ model, ...rest }) => rest)(state), pairing.k);
        const again = await sync.push(pairing, merged, lastSha);
        if (again.ok) { lastSha = again.sha; setSyncStatus('اتزامن بعد الدمج ✓', true); return; }
      }
    }
  }
  setSyncStatus(r.error || 'فشلت المزامنة', false);
}

function pair(code) {
  const p = sync.decodePairing(code);
  if (!p || !p.t || !p.o || !p.r || !p.k) { setSyncStatus('رمز الربط مش صحيح', false); toast('رمز الربط مش صحيح'); return; }
  pairing = p;
  localStorage.setItem(LS_PAIR, JSON.stringify(p));
  setSyncStatus('اتربط ✓');
  toast('اتربط بالتطبيق');
  doPull().then(() => doPush());
}

function unpair() {
  pairing = null;
  lastSha = null;
  localStorage.removeItem(LS_PAIR);
  setSyncStatus('اتفصل الربط — البيانات المحلية لسه موجودة.');
}

function fmtSize(n) {
  n = Number(n) || 0;
  if (n < 1024) return n + ' بايت';
  if (n < 1024 * 1024) return Math.round(n / 1024) + ' ك.ب';
  return (n / 1048576).toFixed(1) + ' م.ب';
}

function renderFiles() {
  const box = $('filesList');
  if (!box) return;
  const files = state.files || [];
  box.innerHTML = '';
  if (!files.length) {
    box.innerHTML = '<p class="hint">لسه مفيش ملفات متزامنة من التطبيق.</p>';
    return;
  }
  files.slice(0, 40).forEach(f => {
    const row = document.createElement('div');
    row.className = 'file-row';
    const name = document.createElement('span');
    name.className = 'file-name';
    name.textContent = f.name || 'ملف';
    const meta = document.createElement('span');
    meta.className = 'hint';
    meta.textContent = fmtSize(f.size) + (f.ts ? ' · ' + new Date(f.ts).toLocaleDateString('ar-EG') : '');
    row.appendChild(name);
    row.appendChild(meta);
    if (f.data) {
      const a = document.createElement('a');
      a.className = 'btn ghost';
      a.textContent = 'تنزيل';
      a.href = 'data:' + (f.mime || 'application/octet-stream') + ';base64,' + f.data;
      a.download = f.name || 'musaed-file';
      row.appendChild(a);
    }
    box.appendChild(row);
  });
  if (files.length > 40) {
    const more = document.createElement('p');
    more.className = 'hint';
    more.textContent = 'و' + (files.length - 40) + ' ملف كمان في التطبيق.';
    box.appendChild(more);
  }
}

// ---------- ربط الأزرار ----------
el.mic.onclick = startRec;
$('btnSend').onclick = () => send();
el.input.addEventListener('keydown', e => { if (e.key === 'Enter') send(); });
$('btnSettings').onclick = () => { renderProviders(); el.settings.classList.remove('hidden'); };
$('btnCloseSettings').onclick = () => el.settings.classList.add('hidden');
el.mode.onclick = () => {
  if (!ensembleAvailable(state)) { toast('وضع الفريق محتاج مفتاحين على الأقل — ضيف مفتاح تاني من الإعدادات'); return; }
  state.ensemble = !state.ensemble;
  saveState(); updateChrome();
  toast(state.ensemble ? 'وضع الفريق شغال (تخطيط ← تنفيذ ← مراجعة)' : 'وضع سريع (مزود واحد)');
};
$('btnCopy').onclick = async () => {
  try { await navigator.clipboard.writeText(lastReplyText || ''); toast('اتنسخ'); }
  catch (e) { toast('مش قادر أنسخ'); }
};
$('btnSpeak').onclick = () => { stopSpeaking(); speak(lastReplyText || ''); };
$('btnSaveFile').onclick = openSaveMenu;
$('btnSaveCode').onclick = saveCode;
$('btnProject').onclick = exportProject;
$('btnClear').onclick = () => {
  state.history = [];
  saveState(); renderHistory();
  el.card.classList.add('hidden');
  toast('اتمسح السجل');
};
$('ensembleToggle').checked = state.ensemble;
$('ensembleToggle').onchange = e => { state.ensemble = e.target.checked; saveState(); updateChrome(); };
$('timeoutInput').value = state.timeoutSec;
$('timeoutInput').onchange = e => {
  let v = parseInt(e.target.value, 10) || 120;
  v = Math.max(30, Math.min(300, v));
  state.timeoutSec = v; e.target.value = v; saveState();
};
$('btnPair').onclick = () => {
  const code = $('pairInput').value.trim();
  if (!code) { toast('الصق رمز الربط'); return; }
  pair(code);
};
$('btnSyncNow').onclick = async () => { if (!pairing) { toast('مش مربوط'); return; } await doPull(); await doPush(); };
$('btnUnpair').onclick = unpair;
$('btnSync').onclick = () => {
  el.settings.classList.remove('hidden');
  renderProviders();
  if (pairing) setSyncStatus('مربوط ✓ — آخر تحديث محلي: ' + new Date(state.updatedAt || Date.now()).toLocaleTimeString('ar-EG'), true);
  else setSyncStatus('مش مربوط — الصق رمز الربط من التطبيق.');
  $('pairInput').scrollIntoView({ behavior: 'smooth', block: 'center' });
};

// شرائح الأوامر
['احسب ٢٥ في ٤', 'الطقس', 'الساعة كام', 'ابحث عن أسعار الذهب', 'افتح يوتيوب'].forEach(c => {
  const b = document.createElement('button');
  b.className = 'chip';
  b.textContent = c;
  b.onclick = () => send(c);
  el.chips.appendChild(b);
});

// إقلاع
updateChrome();
renderHistory();
setSyncStatus(pairing ? 'مربوط — بجيب آخر نسخة…' : 'مش مربوط', false);
if (pairing) doPull();
if (!(state.keys[state.defaultProvider] || '').trim()) {
  setTimeout(() => toast('حط مفتاح مزود من الإعدادات عشان أقدر أجاوب على أي سؤال'), 800);
}
renderFiles();
