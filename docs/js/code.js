// استخراج بلوكات الكود وتحديد الامتداد
export function extractBlocks(text) {
  const out = [];
  if (!text) return out;
  const lines = text.split('\n');
  let i = 0;
  while (i < lines.length) {
    const t = lines[i].trim();
    if (t.startsWith('```') || t.startsWith('~~~')) {
      const fence = t.slice(0, 3);
      const lang = t.slice(3).trim();
      const buf = [];
      let j = i + 1;
      let closed = false;
      while (j < lines.length) {
        if (lines[j].trim().startsWith(fence)) { closed = true; break; }
        buf.push(lines[j]);
        j++;
      }
      const code = buf.join('\n') + '\n';
      if (code.trim()) out.push({ lang, code, ext: extFor(lang, code) });
      i = closed ? j + 1 : j;
    } else i++;
  }
  return out;
}

export function bestBlock(text) {
  const all = extractBlocks(text);
  let best = null;
  for (const b of all) if (!best || b.code.length > best.code.length) best = b;
  return best;
}

export function extFor(lang, code) {
  const l = (lang || '').trim().toLowerCase();
  if (l.startsWith('python') || l === 'py') return 'py';
  if (l === 'js' || l.startsWith('javascript') || l === 'node') return 'js';
  if (l === 'ts' || l.startsWith('typescript')) return 'ts';
  if (l.startsWith('html')) return 'html';
  if (l === 'xml') return 'xml';
  if (l.startsWith('css')) return 'css';
  if (l.startsWith('json')) return 'json';
  if (l.startsWith('sql')) return 'sql';
  if (l === 'sh' || l.startsWith('bash') || l.startsWith('shell')) return 'sh';
  if (l.startsWith('java')) return 'java';
  if (l === 'kt' || l.startsWith('kotlin')) return 'kt';
  if (l === 'c') return 'c';
  if (l.startsWith('cpp') || l === 'c++') return 'cpp';
  if (l === 'cs' || l.startsWith('csharp') || l.startsWith('c#')) return 'cs';
  if (l.startsWith('php')) return 'php';
  if (l.startsWith('yaml') || l === 'yml') return 'yml';
  if (l.startsWith('md') || l.startsWith('markdown')) return 'md';
  if (l.startsWith('swift')) return 'swift';
  if (l === 'go' || l.startsWith('golang')) return 'go';
  if (l.startsWith('rust') || l === 'rs') return 'rs';
  if (l.startsWith('rb') || l.startsWith('ruby')) return 'rb';
  if (l.startsWith('gradle')) return 'gradle';
  if (l.startsWith('docker')) return 'dockerfile';
  if (l.startsWith('text') || l.startsWith('plain')) return 'txt';
  return guess(code);
}

export function guess(code) {
  const c = (code || '').trim();
  if (c.startsWith('<?php')) return 'php';
  if (c.startsWith('<!DOCTYPE') || c.startsWith('<html')) return 'html';
  if (c.startsWith('{') && c.includes('":')) return 'json';
  if (c.includes('public class ') || c.includes('public static void main')) return 'java';
  if (/^def\s+\w+\(.*\):/m.test(c)) return 'py';
  if (c.includes('import ') && (c.includes("from '") || c.includes('from "'))) return 'js';
  if (c.includes('SELECT ') || c.includes('CREATE TABLE')) return 'sql';
  if (c.startsWith('#!/bin/') || c.includes('sudo ')) return 'sh';
  if (c.includes('fun main(') || c.includes('val ')) return 'kt';
  return 'txt';
}
