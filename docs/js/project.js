import { zip } from './zip.js';
import { extractBlocks } from './code.js';

export function buildProject(replyText) {
  const blocks = extractBlocks(replyText);
  const files = [];
  const names = [];
  blocks.forEach((b, i) => {
    const name = `file${i + 1}.${b.ext}`;
    names.push(name);
    files.push({ name, data: b.code });
  });
  let readme = 'مشروع من «مساعدي»\n================\n\nالملفات:\n';
  for (const n of names) readme += `- ${n}\n`;
  readme += '\nالنص الأصلي للرد:\n----------------\n' + (replyText || '');
  files.push({ name: 'README.txt', data: readme });
  files.push({ name: 'reply.md', data: replyText || '' });
  return { bytes: zip(files), names: [...names, 'README.txt', 'reply.md'] };
}
