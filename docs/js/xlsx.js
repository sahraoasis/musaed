import { zip } from './zip.js';
import { tableCols } from './table.js';
import { applySpec, specForColumn, evaluate, dateSerial, timeFraction, num, columnIndex, paramIndex, isMoneyHeader } from './sheet.js';

const esc = s => String(s == null ? '' : s)
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;').replace(/'/g, '&apos;')
  .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, '');

export function colName(n) {
  let s = '';
  while (n > 0) {
    const r = (n - 1) % 26;
    s = String.fromCharCode(65 + r) + s;
    n = Math.floor((n - 1) / 26);
  }
  return s;
}

const widthOf = v => {
  let n = 0;
  for (const ch of String(v == null ? '' : v)) n += ch.charCodeAt(0) < 0x600 ? 1 : 2;
  return Math.min(60, n);
};

const isEmptyRow = r => r.every(v => String(v == null ? '' : v).trim() === '');

function columnTypes(rows) {
  const cols = rows.reduce((m, r) => Math.max(m, r.length), 0);
  const types = [];
  for (let c = 0; c < cols; c++) {
    let date = true, time = true, number = true, any = false;
    for (const r of rows) {
      const v = String(r[c] == null ? '' : r[c]).trim();
      if (!v || v.startsWith('=')) continue;
      any = true;
      if (dateSerial(v) == null) date = false;
      if (timeFraction(v) == null) time = false;
      if (num(v) == null) number = false;
    }
    types[c] = !any ? 0 : date ? 2 : time ? 3 : number ? 1 : 0;
  }
  return types;
}

const SETTINGS_SHEET = 'الإعدادات';
const SETTINGS_REF = "'الإعدادات'!$B$";

function translate(expr, rowNum, t) {
  let e = expr;
  let guard = 0;
  while (e.includes('[') && guard++ < 20) {
    const a = e.indexOf('[');
    const b = e.indexOf(']', a);
    if (b < 0) return null;
    const name = e.slice(a + 1, b).trim();
    const ci = columnIndex(t, name);
    if (ci >= 0) {
      e = e.slice(0, a) + colName(ci + 1) + rowNum + e.slice(b + 1);
      continue;
    }
    const pi = paramIndex(t, name);
    if (pi < 0) return null;
    e = e.slice(0, a) + SETTINGS_REF + (pi + 2) + e.slice(b + 1);
  }
  return e;
}

function settingsSheetXml(t) {
  let s = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
    + `<dimension ref="A1:B${t.params.length + 1}"/>`
    + '<sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews>'
    + '<sheetFormatPr defaultRowHeight="18"/>'
    + '<cols><col min="1" max="1" width="26" customWidth="1"/><col min="2" max="2" width="16" customWidth="1"/></cols>'
    + '<sheetData><row r="1" ht="20" customHeight="1">'
    + '<c r="A1" s="1" t="inlineStr"><is><t>الإعداد</t></is></c>'
    + '<c r="B1" s="1" t="inlineStr"><is><t>القيمة</t></is></c></row>';
  t.params.forEach((p, i) => {
    const r = i + 2;
    s += `<row r="${r}"><c r="A${r}" s="2" t="inlineStr"><is><t xml:space="preserve">${esc(p.name)}</t></is></c>`;
    const time = timeFraction(p.value);
    const n = num(p.value);
    if (time != null && !/^-?\d+$/.test(p.value)) s += `<c r="B${r}" s="5"><v>${time}</v></c>`;
    else if (n != null) s += `<c r="B${r}" s="3"><v>${n}</v></c>`;
    else s += `<c r="B${r}" s="2" t="inlineStr"><is><t xml:space="preserve">${esc(p.value)}</t></is></c>`;
    s += '</row>';
  });
  return s + '</sheetData><pageMargins left="0.4" right="0.4" top="0.6" bottom="0.6" header="0.3" footer="0.3"/></worksheet>';
}

function dataRowXml(rowNum, cells, types, tableRow, t) {
  let out = `<row r="${rowNum}">`;
  cells.forEach((cell, c) => {
    const ref = colName(c + 1) + rowNum;
    const v = String(cell == null ? '' : cell).trim();
    const spec = specForColumn(t, c);
    const isFormulaCol = spec && (spec.expr || v.startsWith('='));
    if (isFormulaCol) {
      const f = spec.expr ? translate(spec.expr, rowNum, t) : v.replace(/^=/, '');
      if (!f) { out += `<c r="${ref}" s="2"/>`; return; }
      const cached = spec.expr ? evaluate(t, tableRow, spec) : null;
      const fstyle = spec.duration ? 7 : (t.headers && isMoneyHeader(t.headers[c]) ? 12 : 6);
      out += `<c r="${ref}" s="${fstyle}"><f>${esc(f)}</f>`;
      if (cached != null) out += `<v>${spec.duration ? cached / 24 : cached}</v>`;
      out += '</c>';
      return;
    }
    const type = types[c] || 0;
    const money = t.headers && isMoneyHeader(t.headers[c]);
    if (type === 2) {
      const serial = dateSerial(v);
      if (serial != null) { out += `<c r="${ref}" s="4"><v>${serial}</v></c>`; return; }
    } else if (type === 3) {
      const fr = timeFraction(v);
      if (fr != null) { out += `<c r="${ref}" s="5"><v>${fr}</v></c>`; return; }
    } else if (type === 1) {
      const n = num(v);
      if (n != null) { out += `<c r="${ref}" s="${money ? 11 : 3}"><v>${n}</v></c>`; return; }
    }
    if (!v) out += `<c r="${ref}" s="2"/>`;
    else out += `<c r="${ref}" s="2" t="inlineStr"><is><t xml:space="preserve">${esc(v)}</t></is></c>`;
  });
  return out + '</row>';
}

function totalsRowXml(rowNum, cells, types, lastDataRow, t) {
  let out = `<row r="${rowNum}" ht="20" customHeight="1">`;
  cells.forEach((cell, c) => {
    const ref = colName(c + 1) + rowNum;
    const v = String(cell == null ? '' : cell).trim();
    const spec = specForColumn(t, c);
    const numeric = !!spec || types[c] === 1;
    if (numeric && lastDataRow >= 2) {
      const range = colName(c + 1) + '2:' + colName(c + 1) + lastDataRow;
      const style = spec && spec.duration ? 10 : (t.headers && isMoneyHeader(t.headers[c]) ? 13 : 9);
      out += `<c r="${ref}" s="${style}"><f>SUM(${range})</f></c>`;
    } else if (!v) out += `<c r="${ref}" s="8"/>`;
    else out += `<c r="${ref}" s="8" t="inlineStr"><is><t xml:space="preserve">${esc(v)}</t></is></c>`;
  });
  return out + '</row>';
}

const STYLES = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
  + '<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
  + '<numFmts count="5"><numFmt numFmtId="164" formatCode="yyyy-mm-dd"/><numFmt numFmtId="165" formatCode="hh:mm"/><numFmt numFmtId="166" formatCode="[h]:mm"/>'
  + '<numFmt numFmtId="167" formatCode="#,##0.00"/><numFmt numFmtId="168" formatCode="#,##0.##"/></numFmts>'
  + '<fonts count="3"><font><sz val="11"/><name val="Arial"/><family val="2"/></font>'
  + '<font><b/><sz val="11"/><color rgb="FF1D2939"/><name val="Arial"/><family val="2"/></font>'
  + '<font><b/><sz val="11"/><color rgb="FF101828"/><name val="Arial"/><family val="2"/></font></fonts>'
  + '<fills count="4"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill>'
  + '<fill><patternFill patternType="solid"><fgColor rgb="FFE8EEFC"/><bgColor indexed="64"/></patternFill></fill>'
  + '<fill><patternFill patternType="solid"><fgColor rgb="FFF2F4F7"/><bgColor indexed="64"/></patternFill></fill></fills>'
  + '<borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border>'
  + '<border><left style="thin"><color rgb="FFC7CEDB"/></left><right style="thin"><color rgb="FFC7CEDB"/></right>'
  + '<top style="thin"><color rgb="FFC7CEDB"/></top><bottom style="thin"><color rgb="FFC7CEDB"/></bottom><diagonal/></border></borders>'
  + '<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>'
  + '<cellXfs count="14">'
  + '<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>'
  + '<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>'
  + '<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="top" wrapText="1" readingOrder="2"/></xf>'
  + '<xf numFmtId="168" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="168" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="166" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>'
  + '<xf numFmtId="168" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="center" readingOrder="2"/></xf>'
  + '<xf numFmtId="166" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="center" readingOrder="2"/></xf>'
  + '<xf numFmtId="167" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="167" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="top" readingOrder="2"/></xf>'
  + '<xf numFmtId="167" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="center" vertical="center" readingOrder="2"/></xf>'
  + '</cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>';

export function buildXlsx(table, spec) {
  const t = applySpec(table, spec);
  const cols = Math.max(1, tableCols(t));
  const hasHeader = !!(t.headers && t.headers.length);
  const rows = t.rows.map(r => {
    const out = [];
    for (let c = 0; c < cols; c++) out.push(r[c] == null ? '' : String(r[c]));
    return out;
  });
  const types = columnTypes(rows);
  const lastCell = colName(cols) + Math.max(1, rows.length + (hasHeader ? 1 : 0));

  let sheet = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
    + '<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>'
    + `<dimension ref="A1:${lastCell}"/>`
    + '<sheetViews><sheetView rightToLeft="1" tabSelected="1" workbookViewId="0">'
    + (hasHeader ? '<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/><selection pane="bottomLeft" activeCell="A2" sqref="A2"/>' : '<selection activeCell="A1" sqref="A1"/>')
    + '</sheetView></sheetViews><sheetFormatPr defaultRowHeight="18"/><cols>';
  for (let c = 0; c < cols; c++) {
    let w = hasHeader ? widthOf(t.headers[c]) : 8;
    for (const r of rows) w = Math.max(w, widthOf(r[c]));
    sheet += `<col min="${c + 1}" max="${c + 1}" width="${Math.min(46, w + 2)}" customWidth="1"/>`;
  }
  sheet += '</cols><sheetData>';
  let rowNum = 1;
  if (hasHeader) {
    let head = `<row r="1" ht="20" customHeight="1">`;
    for (let c = 0; c < cols; c++) {
      head += `<c r="${colName(c + 1)}1" s="1" t="inlineStr"><is><t xml:space="preserve">${esc(t.headers[c] || '')}</t></is></c>`;
    }
    sheet += head + '</row>';
    rowNum = 2;
  }
  rows.forEach((r, i) => {
    if (isEmptyRow(r) && t.totalsRow !== i) return;
    if (t.totalsRow === i) sheet += totalsRowXml(rowNum, r, types, rowNum - 1, t);
    else sheet += dataRowXml(rowNum, r, types, i, t);
    rowNum++;
  });
  sheet += '</sheetData>';
  if (hasHeader) sheet += `<autoFilter ref="A1:${colName(cols)}1"/>`;
  sheet += '<pageMargins left="0.4" right="0.4" top="0.6" bottom="0.6" header="0.3" footer="0.3"/>'
    + '<pageSetup paperSize="9" orientation="landscape" fitToWidth="1" fitToHeight="0"/></worksheet>';

  const files = [
    {
      name: '[Content_Types].xml', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
        + '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
        + '<Default Extension="xml" ContentType="application/xml"/>'
        + '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>'
        + '<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>'
        + (t.params.length ? '<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>' : '')
        + '<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>'
        + '</Types>'
    },
    {
      name: '_rels/.rels', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        + '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>'
        + '</Relationships>'
    },
    {
      name: 'xl/workbook.xml', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
        + '<workbookPr/><sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/>'
        + (t.params.length ? '<sheet name="الإعدادات" sheetId="2" r:id="rId3"/>' : '')
        + '</sheets>'
        + '<calcPr calcId="191029" fullCalcOnLoad="1"/></workbook>'
    },
    {
      name: 'xl/_rels/workbook.xml.rels', data: '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        + '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>'
        + '<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>'
        + (t.params.length ? '<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>' : '')
        + '</Relationships>'
    },
    { name: 'xl/styles.xml', data: STYLES },
    { name: 'xl/worksheets/sheet1.xml', data: sheet }
  ];
  if (t.params.length) files.push({ name: 'xl/worksheets/sheet2.xml', data: settingsSheetXml(t) });
  return zip(files);
}
