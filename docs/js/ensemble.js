import { PROVIDERS, byId, ask } from './providers.js';

export function readyProviders(state) {
  const out = [];
  const def = state.defaultProvider;
  const first = byId(def);
  if ((state.keys[first.id] || '').trim()) out.push(first);
  for (const p of PROVIDERS) {
    if (p.id === first.id) continue;
    if ((state.keys[p.id] || '').trim() && out.length < 3) out.push(p);
  }
  return out;
}

export function ensembleAvailable(state) {
  return readyProviders(state).length >= 2;
}

export function augment(question) {
  return question + '\n\n(تعليمات للنظام: لو الإجابة فيها بيانات جدولية اكتبها كجدول Markdown كامل '
    + 'بصف عنوان وصفوف، ولو فيها كود اكتبه في بلوك ``` مع اسم اللغة. '
    + 'خلي الجدول والكود جاهزين للنسخ، ومن غير أي كلام زيادة عنهم.)';
}

function reviewPrompt(question, draft, second) {
  let s = 'السؤال الأصلي: ' + question + '\n\nمسودة أولى:\n' + draft + '\n\n';
  if (second) s += 'مسودة تانية:\n' + second + '\n\n';
  s += 'مطلوب منك: ادمج أفضل ما في المسودات، صحّح أي معلومة غلط أو ناقصة، ونظّم الإجابة النهائية بالعربي. '
    + 'لو فيه بيانات جدولية اكتبها كجدول Markdown كامل، ولو فيه كود حطه في بلوك ``` مع اسم اللغة. '
    + 'رجّع الإجابة النهائية بس من غير أي تعليق على المراجعة أو على المسودات.';
  return s;
}

export async function runEnsemble(state, question, onStage) {
  const t0 = Date.now();
  const ps = readyProviders(state);
  const timeoutSec = Math.min(state.timeoutSec || 120, 90);
  if (ps.length < 2) {
    const p = byId(state.defaultProvider);
    const r = await ask(p.id, state.keys[p.id], state.model(p.id), question, { timeoutSec, onStage });
    return { ok: r.ok, text: r.text, error: r.error, merged: false, used: r.ok ? [p.label] : [], tookMs: Date.now() - t0 };
  }
  const aug = augment(question);

  if (ps.length === 2) {
    const [a, b] = ps;
    if (onStage) onStage(a.label + ' بيجهز الرد…');
    const draft = await ask(a.id, state.keys[a.id], state.model(a.id), aug, { timeoutSec, onStage });
    if (!draft.ok) {
      if (onStage) onStage(b.label + ' بيجهز الرد…');
      const alt = await ask(b.id, state.keys[b.id], state.model(b.id), aug, { timeoutSec, onStage });
      if (!alt.ok) return { ok: false, text: '', error: alt.error, merged: false, used: [], tookMs: Date.now() - t0 };
      return { ok: true, text: alt.text, merged: false, used: [b.label], tookMs: Date.now() - t0 };
    }
    if (onStage) onStage(b.label + ' بيراجع ويحسّن…');
    const fin = await ask(b.id, state.keys[b.id], state.model(b.id), reviewPrompt(question, draft.text, null), { timeoutSec, onStage });
    const merged = fin.ok && fin.text.trim().length > 20;
    return {
      ok: true,
      text: merged ? fin.text : draft.text,
      merged, used: merged ? [a.label, b.label] : [a.label],
      tookMs: Date.now() - t0
    };
  }

  const [a, b, c] = ps;
  if (onStage) onStage(a.label + ' و' + b.label + ' بيجهزوا الرد…');
  const [da, db] = await Promise.all([
    ask(a.id, state.keys[a.id], state.model(a.id), aug, { timeoutSec }),
    ask(b.id, state.keys[b.id], state.model(b.id), aug, { timeoutSec })
  ]);
  const d1 = da.ok ? da.text : null;
  const d2 = db.ok ? db.text : null;
  if (!d1 && !d2) return { ok: false, text: '', error: da.error || db.error || 'فشلت كل المحاولات', merged: false, used: [], tookMs: Date.now() - t0 };
  if (onStage) onStage(c.label + ' بيدمج الردود…');
  const fin = await ask(c.id, state.keys[c.id], state.model(c.id),
    reviewPrompt(question, d1 || d2, d1 && d2 ? d2 : null), { timeoutSec, onStage });
  const used = [];
  if (d1) used.push(a.label);
  if (d2) used.push(b.label);
  const merged = fin.ok && fin.text.trim().length > 20;
  if (merged) used.push(c.label);
  return {
    ok: true,
    text: merged ? fin.text : (d1 && (!d2 || d1.length >= d2.length) ? d1 : d2),
    merged, used, tookMs: Date.now() - t0
  };
}
