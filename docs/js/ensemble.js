import { PROVIDERS, byId, ask, wantsTable, isPlainQuestion, hasAny, ACTION_WORDS } from './providers.js';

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

/** الطلب محتاج مخرج (جدول/شيت/ملف/كود)؟ ساعتها الفريق يشتغل تلقائيًا. */
const FILE_WORDS = ['ملف', 'تقرير', 'كشف'];
const CODE_WORDS = ['كود', 'تطبيق', 'برنامج', 'سكربت', 'صفحة ويب', 'مشروع', 'html', 'python', 'javascript'];

export function isArtifactRequest(q) {
  const s = String(q || '').toLowerCase().trim();
  if (wantsTable(s)) return true;
  if (isPlainQuestion(s)) return false;
  if (!hasAny(s, ACTION_WORDS)) return false;
  return hasAny(s, FILE_WORDS) || hasAny(s, CODE_WORDS);
}

export function augment(question) {
  if (wantsTable(question)) {
    return question + '\n\n(تعليمات للنظام: المستخدم طلب جدول/شيت، فلازم الإجابة تكون '
      + 'جدول Markdown كامل بس — سطر عناوين، سطر فاصل |---|---|، وصفوف بيانات. '
      + 'ممنوع نقاط أو شرح. متخترعش بيانات مش موجودة.)';
  }
  return question + '\n\n(تعليمات للنظام: لو الإجابة فيها بيانات جدولية اكتبها كجدول Markdown كامل '
    + 'بصف عنوان وصفوف، ولو فيها كود اكتبه في بلوك ``` مع اسم اللغة. '
    + 'خلي الجدول والكود جاهزين للنسخ، ومن غير أي كلام زيادة عنهم.)';
}

function planPrompt(question) {
  return 'أنت المخطِّط في فريق من ثلاث خطوات (مواصفات ← تنفيذ ← فحص).\n'
    + 'طلب المستخدم: ' + question + '\n\n'
    + 'اكتب مواصفات تنفيذ قصيرة جدًا (٦ سطر كحد أقصى) بالعربي:\n'
    + '  الأعمدة: اسم١، اسم٢، اسم٣\n'
    + '- لو الطلب جدول/شيت: اكتب أعمدة الجدول بالظبط (أسماء الأعمدة وترتيبها).\n'
    + '- لو الجدول فيه عمود بيتحسب من أعمدة تانية، اكتب سطر لكل عمود محسوب:\n'
    + '  معادلة: اسم العمود = [اسم العمود الأول] - [اسم العمود التاني]\n'
    + '- ممنوع تحط رقم ثابت جوه المعادلة (زي وقت بداية الدوام أو سعر الساعة أو نسبة خصم). '
    + 'اكتبه سطر لوحده: ثابت: اسم الثابت = القيمة، واستخدمه بالاسم بين أقواس.\n'
    + '- لو الطلب كود أو تطبيق: اكتب الملفات والدوال المطلوبة.\n'
    + '- لو الطلب نص أو شرح: اكتب الأقسام الرئيسية بالترتيب.\n'
    + 'ممنوع تكتب الإجابة نفسها. المواصفات بس.';
}

function producePrompt(question, plan) {
  let s = 'طلب المستخدم: ' + question + '\n\n';
  if (plan && plan.trim()) s += 'خطة الفريق:\n' + plan.trim() + '\n\n';
  s += 'نفّذ الطلب كامل وحوّله لمخرج نهائي جاهز للاستخدام:\n'
    + '- جدول/شيت: جدول Markdown كامل بس (عناوين + صفوف)، من غير نقاط أو شرح.\n'
    + '- كود: كود كامل في بلوك ``` مع اسم اللغة، جاهز للنسخ والتشغيل.\n'
    + '- نص: الإجابة النهائية كاملة، من غير تعليق على الخطة.\n'
    + 'لو الجدول فيه أرقام ضيف صف إجمالي في آخر الجدول، أول خانة فيه كلمة «الإجمالي».\n'
    + 'لو فيه بيانات مش معروفة سيب الخانة فاضية، ومتخترعش أرقام أو أسماء.';
  return s;
}

function reviewPrompt(question, plan, draft) {
  let s = 'طلب المستخدم: ' + question + '\n\n';
  if (plan && plan.trim()) s += 'المواصفات:\n' + plan.trim() + '\n\n';
  s += 'المخرج اللي اتكتب:\n' + draft + '\n\n'
    + 'مهمتك: افحص المخرج على المواصفات وصلّحه قبل ما يتعرض للمستخدم.\n'
    + 'تشيك ليست:\n'
    + '- كل الأعمدة اللي في المواصفات موجودة بنفس الاسم والترتيب؟\n'
    + '- الأعمدة المحسوبة اتحسبت صح في كل صف (والقيم أرقام مش كلام)؟\n'
    + '- فيه صف إجمالي في الآخر لو الجدول فيه أرقام؟\n'
    + '- التواريخ والأوقات والأرقام مكتوبة بشكل نضيف (YYYY-MM-DD / HH:MM / رقم)؟\n'
    + '- مفيش صفوف ناقصة ولا أعمدة فاضية زيادة؟\n'
    + '- حافظ على شكل المخرج: جدول Markdown كامل يفضل جدول، والكود يفضل كود كامل.\n'
    + '- رجّع المخرج النهائي بس، من غير أي كلام عن المراجعة.';
  return s;
}

/** خطوة على أول مزود شغال؛ اللي يفشل بيتشال من باقي الخطوات. */
async function step(state, ps, dead, preferred, prompt, timeoutSec, onStage, label) {
  const order = [preferred, ...ps.filter(p => p.id !== preferred.id)];
  let last = null;
  for (const p of order) {
    if (dead.has(p.id) || !(state.keys[p.id] || '').trim()) continue;
    if (onStage) onStage(p.label + ' ' + label + '…');
    const r = await ask(p.id, state.keys[p.id], state.model(p.id), prompt, { timeoutSec, onStage });
    last = { r, p };
    if (r.ok && r.text && r.text.trim()) return last;
    dead.add(p.id);
  }
  return last;
}

export async function runEnsemble(state, question, onStage) {
  const t0 = Date.now();
  const ps = readyProviders(state);
  const timeoutSec = Math.min(state.timeoutSec || 120, 60);

  // مزود واحد + طلب عادي: الطريق العادي
  if (ps.length < 2 && !isArtifactRequest(question)) {
    const p = byId(state.defaultProvider);
    const r = await ask(p.id, state.keys[p.id], state.model(p.id), question, { timeoutSec, onStage });
    return { ok: r.ok, text: r.text, error: r.error, merged: false, plan: '', used: r.ok ? [p.label] : [], tookMs: Date.now() - t0 };
  }

  const pickOther = avoid => {
    for (const p of ps) {
      if (avoid && p.id === avoid.id) continue;
      if (dead.has(p.id)) continue;
      return p;
    }
    return avoid || ps[0];
  };
  const used = [];
  const dead = new Set();

  const planner = ps[0];
  const planStep = await step(state, ps, dead, planner, planPrompt(question), timeoutSec, onStage, 'بيخطط');
  const planText = planStep && planStep.r.ok ? planStep.r.text.trim().slice(0, 1500) : '';
  if (planStep && planStep.r.ok) used.push(planStep.p.label);
  const planWho = planStep && planStep.p ? planStep.p : planner;

  let draftStep = await step(state, ps, dead, pickOther(planWho), producePrompt(question, planText), timeoutSec, onStage, 'بيكتب المخرج');
  if (!draftStep || !draftStep.r.ok) {
    draftStep = await step(state, ps, dead, pickOther(planWho), augment(question), timeoutSec, onStage, 'بيكتب المخرج');
  }
  if (!draftStep || !draftStep.r.ok) {
    return { ok: false, text: '', error: (draftStep && draftStep.r.error) || 'كل المزودين رجعوا خطأ — جرب تاني بعد شوية.', merged: false, plan: planText, used, tookMs: Date.now() - t0 };
  }
  used.push(draftStep.p.label);
  const draftWho = draftStep.p;

  const reviewStep = await step(state, ps, dead, pickOther(draftWho), reviewPrompt(question, planText, draftStep.r.text), timeoutSec, onStage, 'بيراجع ويصحّح');
  const merged = !!(reviewStep && reviewStep.r.ok && reviewStep.r.text.trim().length > 20);
  if (merged && !used.includes(reviewStep.p.label)) used.push(reviewStep.p.label);
  const teamLine = 'مواصفات: ' + planWho.label + ' · تنفيذ: ' + draftWho.label
    + (merged && reviewStep.p ? ' · فحص: ' + reviewStep.p.label : '');
  return {
    ok: true,
    text: merged ? reviewStep.r.text : draftStep.r.text,
    merged,
    plan: planText,
    teamLine,
    used,
    tookMs: Date.now() - t0
  };
}
