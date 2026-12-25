// أوامر سريعة تشتغل في المتصفح (بدون اتصال/رسايل لأنها حاجات أندرويد)
const norm = s => (s || '')
  .replace(/[\u0660-\u0669]/g, d => String(d.charCodeAt(0) - 0x0660))
  .replace(/[\u06F0-\u06F9]/g, d => String(d.charCodeAt(0) - 0x06F0))
  .replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه')
  .replace(/[\u064B-\u065F\u0640]/g, '')
  .toLowerCase().trim().replace(/\s+/g, ' ');

export function calc(expr) {
  let s = norm(expr)
    .replace(/زائد/g, '+').replace(/ناقص/g, '-').replace(/ضرب/g, '*')
    .replace(/في/g, '*').replace(/تقسيم/g, '/').replace(/علي/g, '/')
    .replace(/يساوي/g, '').replace(/[×xX]/g, '*').replace(/÷/g, '/');
  s = s.replace(/[^0-9+\-*/%^().\s]/g, '').trim();
  if (!/[0-9]/.test(s) || !/[+\-*/%^]/.test(s)) return null;
  try {
    const v = Function('"use strict";return (' + s.replace(/\^/g, '**') + ')')();
    if (typeof v !== 'number' || !isFinite(v)) return null;
    return String(Math.round(v * 1e6) / 1e6);
  } catch (e) { return null; }
}

export function weather(city) {
  const c = (city || '').trim() || 'القاهرة';
  return fetch('https://geocoding-api.open-meteo.com/v1/search?count=1&language=ar&format=json&name=' + encodeURIComponent(c))
    .then(r => r.json())
    .then(g => {
      if (!g.results || !g.results.length) return 'مش لاقي مدينة اسمها «' + c + '»';
      const { latitude, longitude } = g.results[0];
      const url = `https://api.open-meteo.com/v1/forecast?latitude=${latitude}&longitude=${longitude}`
        + '&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m'
        + '&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1';
      return fetch(url).then(r => r.json()).then(j => {
        const cur = j.current || {};
        const d = j.daily || {};
        const t = Math.round(cur.temperature_2m);
        const feels = Math.round(cur.apparent_temperature);
        const max = d.temperature_2m_max ? Math.round(d.temperature_2m_max[0]) : null;
        const min = d.temperature_2m_min ? Math.round(d.temperature_2m_min[0]) : null;
        return `الجو في ${c} دلوقتي ${t}° ${describe(cur.weather_code)}، وباين كأنه ${feels}°`
          + (min != null ? `. النهارده من ${min}° لـ ${max}°` : '')
          + (cur.relative_humidity_2m != null ? `، والرطوبة ${Math.round(cur.relative_humidity_2m)}%` : '') + '.';
      });
    })
    .catch(() => 'مش قادر أجيب الطقس دلوقتي — جرب تاني');
}

function describe(code) {
  if (code === 0) return 'صافي';
  if (code === 1) return 'صافي غالبًا';
  if (code === 2) return 'غيوم متفرقة';
  if (code === 3) return 'غائم';
  if (code === 45 || code === 48) return 'شبورة';
  if (code >= 51 && code <= 57) return 'رشّة خفيفة';
  if (code >= 61 && code <= 65) return 'مطر';
  if (code >= 71 && code <= 77) return 'تلج';
  if (code >= 80 && code <= 82) return 'زخات مطر';
  if (code >= 95) return 'عاصفة رعدية';
  return '';
}

const strip = (t, words) => t.split(' ').filter(w => !words.includes(norm(w).replace(/[؟?!.,،؛:]/g, ''))).join(' ').trim();

/** بيرجّع {handled, text} أو {handled:false} لو الأمر محتاج الذكاء الاصطناعي */
export async function runCommand(raw) {
  const t = norm(raw);
  if (!t) return { handled: true, text: 'اكتب أمر أو اسأل أي حاجة.' };

  if (t.includes('مساعده') || t === 'الاوامر' || t.includes('بتعمل ايه')) {
    return {
      handled: true,
      text: 'أقدر: أحسب أي عملية، أقولك الطقس، الساعة والتاريخ، أفتح موقع، أبحث على جوجل أو يوتيوب، '
        + 'أفتح واتساب على رقم، وأحفظ أي رد كملف Excel أو Word أو CSV أو TXT وأحفظ الكود. '
        + 'وأي سؤال تاني بجاوبه بالذكاء الاصطناعي.'
    };
  }
  if (t.includes('الساعه كام') || t === 'الوقت' || t.includes('كام الساعه')) {
    return { handled: true, text: 'الساعة دلوقتي ' + new Date().toLocaleTimeString('ar-EG', { hour: '2-digit', minute: '2-digit' }) + '.' };
  }
  if (t.includes('التاريخ') || t.includes('تاريخ النهارده') || t.includes('انهي يوم')) {
    return { handled: true, text: 'النهارده ' + new Date().toLocaleDateString('ar-EG', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) + '.' };
  }
  if (t.includes('الطقس') || t.includes('الجو') || t.includes('درجه الحراره') || t.includes('weather')) {
    const city = strip(t, ['الطقس', 'طقس', 'الجو', 'حاله', 'درجه', 'الحراره', 'كام', 'ايه', 'النهارده', 'اليوم', 'في', 'علي', 'weather', 'دلوقتي']);
    return { handled: true, text: await weather(city) };
  }
  if (t.includes('يوتيوب') && /(شغل|ابحث|دور|فيديو|اغنيه|مقطع)/.test(t)) {
    const q = strip(t, ['شغل', 'ابحث', 'دور', 'عن', 'علي', 'في', 'يوتيوب', 'فيديو', 'اغنيه', 'مقطع']);
    if (!q) return { handled: true, text: 'على يوتيوب تبحث عن إيه؟' };
    window.open('https://www.youtube.com/results?search_query=' + encodeURIComponent(q), '_blank');
    return { handled: true, text: 'فتحت نتايج يوتيوب عن «' + q + '».' };
  }
  if (/^(ابحث|دور)/.test(t) || t.includes('بحث عن') || t.startsWith('search')) {
    const q = strip(t, ['ابحث', 'بحث', 'عن', 'دور', 'علي', 'في', 'جوجل', 'search', 'google']);
    if (!q) return { handled: true, text: 'أبحث عن إيه؟' };
    window.open('https://www.google.com/search?q=' + encodeURIComponent(q), '_blank');
    return { handled: true, text: 'فتحت بحث جوجل عن «' + q + '».' };
  }
  if (t.includes('واتس')) {
    const m = t.match(/(\+?\d[\d\s\-]{5,})/);
    if (!m) return { handled: true, text: 'قولي الرقم، مثال: «واتساب لـ ٠١٠…».' };
    let n = m[1].replace(/[\s\-]/g, '').replace(/^\+/, '');
    if (n.startsWith('00')) n = n.slice(2);
    if (n.startsWith('01') && n.length === 11) n = '20' + n.slice(1);
    window.open('https://wa.me/' + n, '_blank');
    return { handled: true, text: 'فتحت واتساب على ' + m[1].trim() + '.' };
  }
  if (t.includes('موقع') || /([a-z0-9-]+\.)+[a-z]{2,}/.test(t)) {
    const dm = t.match(/([a-z0-9-]+\.)+[a-z]{2,}(\/[^\s]*)?/);
    if (dm) {
      window.open('https://' + dm[0], '_blank');
      return { handled: true, text: 'فتحت الموقع.' };
    }
    const sites = { 'جوجل': 'https://www.google.com', 'يوتيوب': 'https://www.youtube.com', 'فيسبوك': 'https://www.facebook.com',
      'انستجرام': 'https://www.instagram.com', 'تويتر': 'https://x.com', 'اكس': 'https://x.com',
      'ويكيبيديا': 'https://ar.wikipedia.org', 'جيميل': 'https://mail.google.com', 'خرايط': 'https://maps.google.com',
      'نتفليكس': 'https://www.netflix.com', 'تيك توك': 'https://www.tiktok.com', 'لينكدان': 'https://www.linkedin.com' };
    for (const k of Object.keys(sites)) {
      if (t.includes(k)) { window.open(sites[k], '_blank'); return { handled: true, text: 'فتحت ' + k + '.' }; }
    }
  }
  if (t.includes('احسب') || t.includes('كام') || t.includes('كم ')) {
    const expr = strip(t, ['احسب', 'احسبلي', 'كام', 'كم', 'يساوي', 'الناتج']);
    const r = calc(expr);
    if (r) return { handled: true, text: 'الناتج ' + r + '.' };
  }
  const bare = calc(t);
  if (bare && /[+\-*/%^]/.test(t)) return { handled: true, text: 'الناتج ' + bare + '.' };
  return { handled: false };
}
