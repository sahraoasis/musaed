// توليد صور مجاني من غير مفتاح عبر Pollinations (موديل sana)
import { isPlainQuestion } from './providers.js';

const KW = ['صورة', 'صور', 'لوجو', 'شعار', 'بوست', 'بوستر', 'تصميم', 'صمم', 'ارسم', 'رسم',
  'غلاف', 'بانر', 'أيقونة', 'ايقونه', 'خلفية', 'image', 'logo', 'poster', 'design', 'draw'];

export function wantsImage(q) {
  const s = String(q || '').toLowerCase().trim();
  if (!s || isPlainQuestion(s)) return false;
  return KW.some(k => s.includes(k));
}

export function promptFor(q) {
  const s = String(q || '').trim();
  const low = s.toLowerCase();
  if (low.includes('لوجو') || low.includes('شعار') || low.includes('logo')) {
    return 'minimal flat vector logo, ' + s + ', clean background, centered, high quality, no text artifacts';
  }
  if (low.includes('بوست') || low.includes('بوستر') || low.includes('poster')) {
    return 'modern social media poster design, ' + s + ', bold typography space, vibrant, high quality';
  }
  return s + ', high quality, detailed, clean composition';
}

export function promptUrl(prompt, w = 768, h = 768) {
  const q = encodeURIComponent(String(prompt || '').trim());
  const width = Math.max(256, Math.min(768, w));
  const height = Math.max(256, Math.min(768, h));
  return `https://image.pollinations.ai/prompt/${q}?width=${width}&height=${height}&model=sana&nologo=false`;
}

const sleep = ms => new Promise(r => setTimeout(r, ms));

/** يرجّع blob الصورة أو خطأ واضح. */
export async function generate(prompt) {
  const url = promptUrl(prompt);
  let lastError = 'مش قادر أولّد الصورة.';
  for (let attempt = 0; attempt < 3; attempt++) {
    try {
      const res = await fetch(url, { headers: { Accept: 'image/*' } });
      if (res.ok) {
        const blob = await res.blob();
        if (blob.size < 1000) return { ok: false, error: 'الصورة رجعت فاضية — جرّب تاني.' };
        return { ok: true, blob, url };
      }
      if (res.status === 402) {
        const ra = parseInt(res.headers.get('retry-after') || '20', 10);
        const wait = Math.min(60, Math.max(5, isNaN(ra) ? 20 : ra));
        lastError = `حد التوليد المجاني (صورة كل ٤٥ ثانية) — استنى ${wait} ثانية وجرب تاني.`;
        if (attempt < 2) { await sleep(wait * 1000); continue; }
        return { ok: false, error: lastError };
      }
      if (res.status >= 500) {
        lastError = 'خدمة الصور مشغولة دلوقتي — جرّب بعد شوية.';
        if (attempt < 2) { await sleep(3000); continue; }
        return { ok: false, error: lastError };
      }
      return { ok: false, error: `مش قادر أولّد الصورة (HTTP ${res.status}).` };
    } catch (e) {
      lastError = 'مش قادر أوصل لخدمة الصور — اتأكد من النت.';
      if (attempt < 2) { await sleep(2000); continue; }
      return { ok: false, error: lastError };
    }
  }
  return { ok: false, error: lastError };
}
