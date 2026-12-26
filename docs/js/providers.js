// مزودو الذكاء الاصطناعي — كلهم OpenAI-compatible ما عدا Gemini وله محوّل
export const PROVIDERS = [
  { id: 'gemini', label: 'Gemini (Google)', url: 'https://generativelanguage.googleapis.com/v1beta/models/',
    model: 'gemini-3.5-flash-lite', keyUrl: 'https://aistudio.google.com/apikey', gemini: true },
  { id: 'groq', label: 'Groq', url: 'https://api.groq.com/openai/v1',
    model: 'llama-3.3-70b-versatile', keyUrl: 'https://console.groq.com/keys' },
  { id: 'openrouter', label: 'OpenRouter', url: 'https://openrouter.ai/api/v1',
    model: 'google/gemma-4-31b-it:free', keyUrl: 'https://openrouter.ai/keys' },
  { id: 'mistral', label: 'Mistral', url: 'https://api.mistral.ai/v1',
    model: 'mistral-small-latest', keyUrl: 'https://console.mistral.ai/api-keys' },
  { id: 'huggingface', label: 'Hugging Face', url: 'https://router.huggingface.co/v1',
    model: 'meta-llama/Llama-3.1-8B-Instruct', keyUrl: 'https://huggingface.co/settings/tokens' },
  { id: 'anthropic', label: 'Claude (Anthropic)', url: 'https://api.anthropic.com/v1',
    model: 'claude-haiku-5-5', keyUrl: 'https://platform.claude.com/settings/keys', anthropic: true },
  { id: 'github', label: 'GitHub Models', url: 'https://models.github.ai/inference',
    model: 'openai/gpt-4.1', keyUrl: 'https://github.com/settings/tokens' },
  { id: 'cloudflare', label: 'Cloudflare Workers AI', url: 'https://api.cloudflare.com/client/v4/accounts/',
    model: '@cf/meta/llama-3.1-8b-instruct', keyUrl: 'https://dash.cloudflare.com/profile/api-tokens', cloudflare: true }
];

/** مفتاح كلاودفلير شكله account_id:token */
export function splitCloudflare(key) {
  const parts = String(key || '').trim().split(/[:|\s]+/);
  if (parts.length < 2) return null;
  const account = parts[0].trim();
  const token = parts.slice(1).join(':').trim();
  if (account.length < 10 || token.length < 10) return null;
  return { account, token };
}

export const ANTHROPIC_VERSION = '2023-06-01';

export const SYSTEM = 'أنت «مساعدي»، مساعد عربي. ردودك بالعربي وبأسلوب بسيط ومباشر من غير مقدمات. '
  + 'خلي الرد قصير (٢ إلى ٤ جمل) إلا لو المستخدم طلب تفصيل، ولو فيه خطوات اكتبها كنقاط قصيرة.';

export const TABLE_RULE = 'المستخدم طلب جدول/شيت. ردك لازم يكون جدول Markdown واحد بس: '
  + 'سطر العناوين، وبعده سطر فاصل فيه شرطات مثل |---|---|، وبعده صفوف البيانات. '
  + 'ممنوع تكتب نقاط أو شرح أو مقدمات قبل الجدول أو بعده. خلي الخانة فاضية لو القيمة مش معروفة.';

const TABLE_WORDS = ['جدول', 'شيت', 'اكسل', 'إكسل', 'excel', 'sheet', 'spreadsheet', 'xlsx', 'csv'];
export const ACTION_WORDS = ['اعمل', 'أعمل', 'اعملي', 'اعمللي', 'طلع', 'طلعلي', 'صمم', 'حضّر', 'حضرلي',
  'جهز', 'جهّز', 'اكتب', 'اكتبلي', 'عايز', 'عاوز', 'محتاج', 'ابني', 'برمج', 'اعمله', 'حولي'];
const QUESTION_WORDS = ['ايه', 'إيه', 'ازاي', 'إزاي', 'ليه', 'لماذا', 'هل', 'متى', 'فين', 'كام', 'كم',
  'معنى', 'اشرح', 'شرح', 'فسر', 'وضح', 'وضّح', 'عرفني', 'علمني', 'قولي', 'يعني', 'ما هو', 'ما هي'];

export const hasAny = (q, words) => words.some(w => String(q || '').includes(w));

const CAPABILITY_WORDS = ['تعرف تعمل', 'بتعمل ايه', 'تعمل ايه', 'تقدر تعمل', 'ايه اللي تعرفه',
  'قدراتك', 'انت مين', 'مين انت', 'عرفني بنفسك', 'بتقدر تعمل', 'بتعرف تعمل ايه', 'ايه امكانياتك', 'امكانياتك ايه'];

/** سؤال عادي مش طلب مخرج */
export function isPlainQuestion(q) {
  const s = String(q || '').toLowerCase().trim();
  if (hasAny(s, CAPABILITY_WORDS)) return true;
  if (hasAny(s, ACTION_WORDS)) return false;
  return hasAny(s, QUESTION_WORDS);
}

/** فعل طلب من غير مفعول واضح → سؤال توضيح بدل التخمين */
export function needsClarification(q) {
  const s = String(q || '').toLowerCase().trim();
  if (!s || s.length > 60) return false;
  if (hasAny(s, CAPABILITY_WORDS)) return false;
  if (!hasAny(s, ACTION_WORDS)) return false;
  const objects = ['جدول', 'شيت', 'اكسل', 'إكسل', 'excel', 'sheet', 'xlsx', 'csv', 'ملف', 'تقرير',
    'كشف', 'كود', 'تطبيق', 'برنامج', 'سكربت', 'صفحة', 'مشروع', 'html', 'python', 'javascript',
    'صورة', 'pdf', 'وورد', 'word'];
  return !hasAny(s, objects);
}

export function wantsTable(q) {
  const s = String(q || '').toLowerCase().trim();
  if (!hasAny(s, TABLE_WORDS)) return false;
  return !isPlainQuestion(s);
}

export function systemFor(q) {
  return wantsTable(q) ? SYSTEM + '\n\n' + TABLE_RULE : SYSTEM;
}

export const GEMINI_CHAIN = ['gemini-2.0-flash', 'gemini-2.5-flash', 'gemini-flash-latest'];

export const byId = id => PROVIDERS.find(p => p.id === id) || PROVIDERS[0];

function mapError(code, msg, p) {
  const low = (msg || '').toLowerCase();
  if (code === 400) {
    if (low.includes('api key') || low.includes('api_key') || low.includes('credential')) return 'المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات.';
    if (low.includes('model')) return 'الموديل مش متاح للمفتاح ده — غيّر اسم الموديل.';
    if (low.includes('credit balance') || low.includes('billing') || low.includes('quota') || low.includes('payment')) {
      return 'مفتاح ' + p.label + ' شغال، بس مفيش رصيد كفاية. كلود مدفوع مسبقًا — اشحن من '
        + 'platform.claude.com/settings/billing (أقل شحن ٥ دولار)، أو استخدم مزود مجاني زي Gemini أو Groq.';
    }
    return 'الطلب مرفوض: ' + (msg || '').slice(0, 160);
  }
  if (code === 401) return 'المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات.';
  if (code === 402) return 'الرصيد خلص عند ' + p.label + ' — اشحن المحفظة أو غيّر المزود.';
  if (code === 403) {
    if (p.id === 'github') return 'توكن GitHub مش عليه صلاحية Models. اعمل توكن fine-grained وفعّل عليه Models: read.';
    if (p.id === 'cloudflare') return 'توكن Cloudflare مش عليه صلاحية Workers AI. اعمل توكن بصلاحية Workers AI Read.';
    return 'المفتاح مش مسموح له بالموديل ده.';
  }
  if (code === 404) return 'الموديل مش موجود — غيّر اسم الموديل.';
  if (code === 429) {
    if (p.id === 'github') return 'خلص حد GitHub Models المجاني (١٠–١٥ طلب/دقيقة و٥٠–١٥٠/يوم). استنى أو استخدم مزود تاني.';
    if (p.id === 'cloudflare') return 'خلص حد Cloudflare المجاني (١٠ آلاف neuron يوميًا). بيتجدد ٠٠:٠٠ UTC.';
    return 'وصلت لحد الاستخدام في ' + p.label + ' — استنى دقيقة وجرب تاني، أو خلي الفريق يستخدم مزود تاني.';
  }
  if (code >= 500) return 'سيرفر ' + p.label + ' مش متاح دلوقتي — جرب تاني.';
  return 'خطأ HTTP ' + code;
}

async function fetchWithTimeout(url, opts, ms) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort('timeout'), ms);
  try {
    return await fetch(url, { ...opts, signal: ctrl.signal });
  } finally {
    clearTimeout(timer);
  }
}

async function attempt(providerId, key, model, question, timeoutMs) {
  const p = byId(providerId);
  const out = { ok: false, text: '', error: '', code: 0, retryable: false, model };
  let url, body, headers = { 'Content-Type': 'application/json' };
  if (p.gemini) {
    url = p.url + encodeURIComponent(model) + ':generateContent?key=' + encodeURIComponent(key);
    body = {
      contents: [{ role: 'user', parts: [{ text: question }] }],
      systemInstruction: { parts: [{ text: systemFor(question) }] },
      generationConfig: { temperature: 0.6, maxOutputTokens: 900 }
    };
  } else if (p.cloudflare) {
    const cf = splitCloudflare(key);
    if (!cf) {
      out.error = 'مفتاح Cloudflare لازم يكون بالشكل ده: account_id:token — الأكاونت آي دي من صفحة Workers AI، '
        + 'والتوكن من My Profile ← API Tokens بصلاحية Workers AI Read.';
      return out;
    }
    url = p.url + cf.account + '/ai/v1/chat/completions';
    headers.Authorization = 'Bearer ' + cf.token;
    body = {
      model, temperature: 0.6, max_tokens: 2000,
      messages: [{ role: 'system', content: systemFor(question) }, { role: 'user', content: question }]
    };
  } else if (p.anthropic) {
    url = p.url + '/messages';
    headers['x-api-key'] = key;
    headers['anthropic-version'] = ANTHROPIC_VERSION;
    headers['anthropic-dangerous-direct-browser-access'] = 'true';
    body = {
      model, max_tokens: 2000, system: systemFor(question),
      messages: [{ role: 'user', content: question }]
    };
  } else {
    url = p.url + '/chat/completions';
    headers.Authorization = 'Bearer ' + key;
    if (p.id === 'github') {
      headers.Accept = 'application/vnd.github+json';
      headers['X-GitHub-Api-Version'] = '2022-11-28';
    }
    if (p.id === 'openrouter') { headers['HTTP-Referer'] = location.origin; headers['X-Title'] = 'Musaed Web'; }
    body = {
      model, temperature: 0.6, max_tokens: 900,
      messages: [{ role: 'system', content: systemFor(question) }, { role: 'user', content: question }]
    };
  }
  let res, raw;
  try {
    res = await fetchWithTimeout(url, { method: 'POST', headers, body: JSON.stringify(body) }, timeoutMs);
    raw = await res.text();
  } catch (e) {
    out.error = (e && e.name === 'AbortError')
      ? `المزود اتأخر في الرد (أكتر من ${Math.round(timeoutMs / 1000)} ثانية). جرّب تاني أو قصّر السؤال.`
      : 'مش قادر أوصل لسيرفر ' + p.label + ' — النت ضعيف أو اتقطع.';
    out.retryable = e && e.name === 'AbortError';
    return out;
  }
  out.code = res.status;
  let json = null;
  try { json = JSON.parse(raw); } catch (_) { }
  if (!json) { out.error = 'رد غير مفهوم من المزود (HTTP ' + res.status + ')'; return out; }
  if (p.gemini) {
    const cands = json.candidates || [];
    if (cands.length) {
      const parts = (cands[0].content && cands[0].content.parts) || [];
      const text = parts.map(x => x.text || '').filter(Boolean).join('\n');
      if (text.trim()) { out.ok = true; out.text = text.trim(); return out; }
      if (cands[0].finishReason === 'SAFETY' || cands[0].finishReason === 'PROHIBITED_CONTENT') {
        out.error = 'المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.';
        return out;
      }
    }
    if (json.promptFeedback && json.promptFeedback.blockReason) {
      out.error = 'المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.';
      return out;
    }
  } else if (p.cloudflare) {
    const cf = splitCloudflare(key);
    if (!cf) {
      out.error = 'مفتاح Cloudflare لازم يكون بالشكل ده: account_id:token — الأكاونت آي دي من صفحة Workers AI، '
        + 'والتوكن من My Profile ← API Tokens بصلاحية Workers AI Read.';
      return out;
    }
    url = p.url + cf.account + '/ai/v1/chat/completions';
    headers.Authorization = 'Bearer ' + cf.token;
    body = {
      model, temperature: 0.6, max_tokens: 2000,
      messages: [{ role: 'system', content: systemFor(question) }, { role: 'user', content: question }]
    };
  } else if (p.anthropic) {
    const blocks = (json.content || []).filter(b => (b.type || 'text') === 'text').map(b => b.text || '').filter(Boolean);
    if (blocks.length) { out.ok = true; out.text = blocks.join('\n').trim(); return out; }
    if (json.stop_reason === 'refusal') {
      out.error = 'المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.';
      return out;
    }
  } else {
    const ch = json.choices || [];
    if (ch.length && ch[0].message && (ch[0].message.content || '').trim()) {
      out.ok = true; out.text = ch[0].message.content.trim();
      return out;
    }
  }
  const msg = (json.error && (json.error.message || json.error)) || json.detail;
  if (msg) {
    out.error = mapError(res.status, typeof msg === 'string' ? msg : JSON.stringify(msg), p);
    out.retryable = res.status >= 500;
    return out;
  }
  if (res.status >= 500) { out.error = mapError(res.status, '', p); out.retryable = true; return out; }
  if (res.status >= 200 && res.status < 300) { out.error = 'المزود رجّع رد فاضي — جرّب تعيد صياغة السؤال أو غيّر الموديل.'; return out; }
  out.error = mapError(res.status, '', p);
  return out;
}

const sleep = ms => new Promise(r => setTimeout(r, ms));

export async function ask(providerId, key, model, question, opts = {}) {
  const timeoutMs = (opts.timeoutSec || 120) * 1000;
  const p = byId(providerId);
  if (!key) return { ok: false, text: '', error: 'مفيش مفتاح لـ ' + p.label + '. افتح الإعدادات وحط المفتاح.' };
  if (p.gemini) return askGemini(key, model, question, timeoutMs, opts);
  let r = await attempt(providerId, key, model, question, timeoutMs);
  if (r.retryable) {
    if (opts.onStage) opts.onStage('بحاول تاني…');
    await sleep(2000);
    r = await attempt(providerId, key, model, question, timeoutMs);
  }
  return r;
}

async function askGemini(key, chosen, question, timeoutMs, opts) {
  const chain = [];
  if (chosen && chosen.trim()) chain.push(chosen.trim());
  for (const m of GEMINI_CHAIN) if (!chain.includes(m)) chain.push(m);
  let last = null;
  for (let i = 0; i < chain.length; i++) {
    const model = chain[i];
    let r = await attempt('gemini', key, model, question, timeoutMs);
    if (!r.ok && (r.retryable || r.code === 429 || r.code === 503)) {
      if (opts.onStage) opts.onStage('جوجل مشغول — بجرب تاني…');
      await sleep(3000);
      r = await attempt('gemini', key, model, question, timeoutMs);
    }
    if (r.ok) { r.model = model; return r; }
    last = r;
    const modelIssue = r.code === 404 || r.code === 503 || r.code === 429
      || (r.code === 400 && /موديل|model/i.test(r.error || ''));
    if (!modelIssue) break;
    if (i + 1 < chain.length && opts.onStage) opts.onStage('بجرب موديل تاني…');
  }
  if (last && (last.code === 503 || last.code === 429)) {
    last.error = 'جوجل مشغول أو الموديل مش متاح دلوقتي — جرب تاني بعد شوية أو غيّر الموديل.';
  }
  return last || { ok: false, error: 'فشل الطلب' };
}

/** قائمة الموديلات المتاحة فعلًا بالمفتاح. */
export async function listModels(providerId, key) {
  const p = byId(providerId);
  let k = key;
  let url;
  const headers = {};
  if (p.gemini) {
    url = 'https://generativelanguage.googleapis.com/v1beta/models?key=' + encodeURIComponent(k);
  } else if (p.anthropic) {
    url = 'https://api.anthropic.com/v1/models?limit=100';
    headers['x-api-key'] = k;
    headers['anthropic-version'] = ANTHROPIC_VERSION;
    headers['anthropic-dangerous-direct-browser-access'] = 'true';
  } else if (p.cloudflare) {
    const cf = splitCloudflare(k);
    if (!cf) return [];
    url = 'https://api.cloudflare.com/client/v4/accounts/' + cf.account + '/ai/models/search?per_page=100';
    headers.Authorization = 'Bearer ' + cf.token;
  } else {
    url = p.url + '/models';
    headers.Authorization = 'Bearer ' + k;
    if (p.id === 'github') {
      headers.Accept = 'application/vnd.github+json';
      headers['X-GitHub-Api-Version'] = '2022-11-28';
    }
  }
  try {
    const res = await fetchWithTimeout(url, { headers }, 20000);
    if (!res.ok) return [];
    const json = await res.json();
    if (p.gemini) {
      return (json.models || [])
        .filter(m => !m.supportedGenerationMethods || m.supportedGenerationMethods.includes('generateContent'))
        .map(m => String(m.name || '').replace(/^models\//, '')).filter(Boolean).sort();
    }
    if (p.anthropic) return (json.data || []).map(m => m.id).filter(Boolean).sort();
    if (p.cloudflare) return (json.result || []).map(m => m.name).filter(Boolean).sort();
    const arr = json.data || json.models || [];
    return arr.map(m => m.id || m.name).filter(Boolean).sort();
  } catch (e) {
    return [];
  }
}
