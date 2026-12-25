import { zip } from './zip.js';
import { tableCols } from './table.js';
import { display } from './sheet.js';

const esc = s => String(s == null ? '' : s)
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;').replace(/'/g, '&apos;')
  .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '');

function para(text, bold) {
  return '<w:p><w:pPr><w:bidi/>' + (bold ? '<w:spacing w:after="120"/>' : '') + '</w:pPr>'
    + '<w:r><w:rPr><w:rtl/>' + (bold ? '<w:b/><w:bCs/>' : '') + '</w:rPr>'
    + '<w:t xml:space="preserve">' + esc(text) + '</w:t></w:r></w:p>';
}

function rowXml(cells, header) {
  let s = '<w:tr>' + (header ? '<w:trPr><w:tblHeader/><w:cantSplit/></w:trPr>' : '<w:trPr><w:cantSplit/></w:trPr>');
  for (const c of cells) {
    const shade = header ? '<w:shd w:val="clear" w:color="auto" w:fill="E8EEFC"/>' : '';
    s += '<w:tc><w:tcPr><w:tcW w:w="2000" w:type="dxa"/>' + shade + '</w:tcPr>'
      + '<w:p><w:pPr><w:bidi/></w:pPr><w:r><w:rPr><w:rtl/>' + (header ? '<w:b/><w:bCs/>' : '') + '</w:rPr>'
      + '<w:t xml:space="preserve">' + esc(c) + '</w:t></w:r></w:p></w:tc>';
  }
  return s + '</w:tr>';
}

function tableXml(t) {
  const cols = Math.max(1, tableCols(t));
  let s = '<w:tbl><w:tblPr><w:bidiVisual/><w:tblW w:w="0" w:type="auto"/><w:jc w:val="right"/><w:tblBorders>';
  for (const side of ['top', 'left', 'bottom', 'right', 'insideH', 'insideV']) {
    s += `<w:${side} w:val="single" w:sz="6" w:space="0" w:color="999999"/>`;
  }
  s += '</w:tblBorders></w:tblPr><w:tblGrid>';
  for (let i = 0; i < cols; i++) s += '<w:gridCol w:w="2000"/>';
  s += '</w:tblGrid>';
  s += rowXml(t.headers, true);
  t.rows.forEach((r, i) => {
    const out = [];
    for (let c = 0; c < r.length; c++) out.push(display(t, i, c));
    s += rowXml(out, false);
  });
  return s + '</w:tbl>' + para('', false);
}

export function buildDocx(title, body, table) {
  let doc = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>';
  if (title && title.trim()) doc += para(title, true);
  if (table) doc += tableXml(table);
  const text = body || '';
  if (!table || !text.trim()) {
    for (const line of text.split('\n')) doc += para(line, false);
  } else if (text.trim()) {
    doc += para('', false) + para('النص الأصلي:', true);
    for (const line of text.split('\n')) doc += para(line, false);
  }
  doc += '<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>'
    + '<w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr>'
    + '</w:body></w:document>';

  return zip([
    {
      name: '[Content_Types].xml', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
        + '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
        + '<Default Extension="xml" ContentType="application/xml"/>'
        + '<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>'
        + '<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>'
        + '</Types>'
    },
    {
      name: '_rels/.rels', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        + '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>'
        + '</Relationships>'
    },
    {
      name: 'word/_rels/document.xml.rels', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        + '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>'
        + '</Relationships>'
    },
    {
      name: 'word/styles.xml', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
        + '<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Arial" w:hAnsi="Arial" w:cs="Arial"/>'
        + '<w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr></w:rPrDefault></w:docDefaults>'
        + '<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/>'
        + '<w:pPr><w:bidi/></w:pPr></w:style></w:styles>'
    },
    { name: 'word/document.xml', data: doc }
  ]);
}
