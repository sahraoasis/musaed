import { PROVIDERS, byId, ask, wantsTable } from './providers.js';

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
export function isArtifactRequest(q) {
  const s = String(q || '').toLowerCase();
  if (wantsTable(s)) return true;
  const kw = ['ملف', 'تقرير', 'قائمة', 'كشف', 'csv', 'pdf', 'وورد', 'word', 'docx',
    'كود', 'تطبيق', 'صفحة', 'مشروع', 'برنامج', 'سكربت', 'python', 'javascript', 'html'];
  return kw.some(k => s.includes(k));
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

  const planner = ps[0];
  const producer = ps.length >= 2 ? ps[1] : ps[0];
  const reviewer = ps.length >= 3 ? ps[2] : ps[0];
  const used = [];

  if (onStage) onStage(planner.label + ' بيخطط…');
  const plan = await ask(planner.id, state.keys[planner.id], state.model(planner.id),
    planPrompt(question), { timeoutSec, onStage });
  const planText = plan.ok ? plan.text.trim().slice(0, 1200) : '';
  if (plan.ok) used.push(planner.label);

  if (onStage) onStage(producer.label + ' بيكتب المخرج…');
  let draft = await ask(producer.id, state.keys[producer.id], state.model(producer.id),
    producePrompt(question, planText), { timeoutSec, onStage });
  if (!draft.ok) {
    if (onStage) onStage(planner.label + ' بيكتب المخرج…');
    draft = await ask(planner.id, state.keys[planner.id], state.model(planner.id),
      augment(question), { timeoutSec, onStage });
    if (!draft.ok) {
      return { ok: false, text: '', error: draft.error, merged: false, plan: planText, used, tookMs: Date.now() - t0 };
    }
  } else {
    used.push(producer.label);
  }

  if (onStage) onStage(reviewer.label + ' بيراجع ويصحّح…');
  const fin = await ask(reviewer.id, state.keys[reviewer.id], state.model(reviewer.id),
    reviewPrompt(question, planText, draft.text), { timeoutSec, onStage });
  const merged = fin.ok && fin.text.trim().length > 20;
  if (merged && !used.includes(reviewer.label)) used.push(reviewer.label);
  return {
    ok: true,
    text: merged ? fin.text : draft.text,
    merged,
    plan: planText,
    used,
    tookMs: Date.now() - t0
  };
}
