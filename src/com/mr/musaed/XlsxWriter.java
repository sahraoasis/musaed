package com.mr.musaed;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** كاتب XLSX بسيط بـ zip + XML من غير أي مكتبة خارجية. الورقة RTL وصف العناوين مثبّت ومنسّق. */
public final class XlsxWriter {

    private XlsxWriter() {}

    /** صفوف نظيفة: كل صف مكمّل لعدد الأعمدة، والصفوف الفاضية مش متضمنة. */
    static List<List<String>> normalize(TableParser.Table t) {
        int cols = Math.max(1, t.cols());
        List<List<String>> out = new ArrayList<>();
        for (List<String> r : t.rows) {
            List<String> row = new ArrayList<>();
            boolean any = false;
            for (int c = 0; c < cols; c++) {
                String v = c < r.size() && r.get(c) != null ? r.get(c) : "";
                if (!v.trim().isEmpty()) any = true;
                row.add(v);
            }
            out.add(row);
        }
        return out;
    }

    public static byte[] build(TableParser.Table t) throws Exception {
        int cols = Math.max(1, t.cols());
        List<List<String>> rows = normalize(t);
        List<String> head = new ArrayList<>();
        boolean hasHeader = !t.headers.isEmpty();
        if (hasHeader) {
            for (int c = 0; c < cols; c++) {
                head.add(c < t.headers.size() && t.headers.get(c) != null ? t.headers.get(c) : "");
            }
        }

        int totalRows = rows.size() + (hasHeader ? 1 : 0);
        if (totalRows == 0) totalRows = 1;
        String lastCell = col(cols) + Math.max(1, totalRows);

        StringBuilder sheet = new StringBuilder();
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sheet.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sheet.append("<sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>");
        sheet.append("<dimension ref=\"A1:").append(lastCell).append("\"/>");
        sheet.append("<sheetViews><sheetView rightToLeft=\"1\" tabSelected=\"1\" workbookViewId=\"0\">");
        if (hasHeader) {
            sheet.append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>");
            sheet.append("<selection pane=\"bottomLeft\" activeCell=\"A2\" sqref=\"A2\"/>");
        } else {
            sheet.append("<selection activeCell=\"A1\" sqref=\"A1\"/>");
        }
        sheet.append("</sheetView></sheetViews>");
        sheet.append("<sheetFormatPr defaultRowHeight=\"18\"/>");

        sheet.append("<cols>");
        for (int c = 0; c < cols; c++) {
            int w = 8;
            if (hasHeader) w = Math.max(w, width(head.get(c)));
            for (List<String> r : rows) w = Math.max(w, width(r.get(c)));
            w = Math.min(46, w + 2);
            sheet.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1)
                    .append("\" width=\"").append(w).append("\" customWidth=\"1\"/>");
        }
        sheet.append("</cols>");

        sheet.append("<sheetData>");
        int rowNum = 1;
        if (hasHeader) sheet.append(row(rowNum++, head, true, -1));
        int[] types = columnTypes(rows);
        int dataRows = rows.size() - (t.totalsRow >= 0 ? 1 : 0);
        for (int i = 0; i < rows.size(); i++) {
            List<String> r = rows.get(i);
            if (isEmpty(r) && t.totalsRow != i) continue;
            if (t.totalsRow == i) {
                sheet.append(totalsRow(rowNum, r, types, rowNum - 1, t));
            } else {
                sheet.append(dataRow(rowNum, r, types, i, t));
            }
            rowNum++;
        }
        sheet.append("</sheetData>");
        if (hasHeader) sheet.append("<autoFilter ref=\"A1:").append(col(cols)).append("1\"/>");
        sheet.append("<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>");
        sheet.append("<pageSetup paperSize=\"9\" orientation=\"landscape\" fitToWidth=\"1\" fitToHeight=\"0\"/>");
        sheet.append("</worksheet>");

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bos);
        put(zip, "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                        + (t.params.isEmpty() ? "" : "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
                        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                        + "</Types>");
        put(zip, "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                        + "</Relationships>");
        put(zip, "xl/workbook.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                        + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                        + "<workbookPr/>"
                        + "<sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/>"
                        + (t.params.isEmpty() ? "" : "<sheet name=\"" + SETTINGS_SHEET + "\" sheetId=\"2\" r:id=\"rId3\"/>")
                        + "</sheets>"
                        + "<calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>");
        put(zip, "xl/_rels/workbook.xml.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                        + (t.params.isEmpty() ? "" : "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>")
                        + "</Relationships>");
        put(zip, "xl/styles.xml", STYLES);
        put(zip, "xl/worksheets/sheet1.xml", sheet.toString());
        if (!t.params.isEmpty()) put(zip, "xl/worksheets/sheet2.xml", settingsSheet(t));
        zip.close();
        return bos.toByteArray();
    }

    private static final String STYLES =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                    + "<numFmts count=\"5\">"
                    + "<numFmt numFmtId=\"164\" formatCode=\"yyyy-mm-dd\"/>"
                    + "<numFmt numFmtId=\"165\" formatCode=\"hh:mm\"/>"
                    + "<numFmt numFmtId=\"166\" formatCode=\"[h]:mm\"/>"
                    + "<numFmt numFmtId=\"167\" formatCode=\"#,##0.00\"/>"
                    + "<numFmt numFmtId=\"168\" formatCode=\"#,##0.##\"/>"
                    + "</numFmts>"
                    + "<fonts count=\"3\">"
                    + "<font><sz val=\"11\"/><name val=\"Arial\"/><family val=\"2\"/></font>"
                    + "<font><b/><sz val=\"11\"/><color rgb=\"FF1D2939\"/><name val=\"Arial\"/><family val=\"2\"/></font>"
                    + "<font><b/><sz val=\"11\"/><color rgb=\"FF101828\"/><name val=\"Arial\"/><family val=\"2\"/></font>"
                    + "</fonts>"
                    + "<fills count=\"4\">"
                    + "<fill><patternFill patternType=\"none\"/></fill>"
                    + "<fill><patternFill patternType=\"gray125\"/></fill>"
                    + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE8EEFC\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                    + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF2F4F7\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                    + "</fills>"
                    + "<borders count=\"2\">"
                    + "<border><left/><right/><top/><bottom/><diagonal/></border>"
                    + "<border><left style=\"thin\"><color rgb=\"FFC7CEDB\"/></left>"
                    + "<right style=\"thin\"><color rgb=\"FFC7CEDB\"/></right>"
                    + "<top style=\"thin\"><color rgb=\"FFC7CEDB\"/></top>"
                    + "<bottom style=\"thin\"><color rgb=\"FFC7CEDB\"/></bottom><diagonal/></border>"
                    + "</borders>"
                    + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                    + "<cellXfs count=\"14\">"
                    + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"                      // 0 default
                    + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\" readingOrder=\"2\"/></xf>"  // 1 header
                    + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"right\" vertical=\"top\" wrapText=\"1\" readingOrder=\"2\"/></xf>"   // 2 text
                    + "<xf numFmtId=\"168\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 3 number
                    + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 4 date
                    + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 5 time
                    + "<xf numFmtId=\"168\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 6 formula number
                    + "<xf numFmtId=\"166\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 7 formula duration
                    + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\" readingOrder=\"2\"/></xf>" // 8 totals text
                    + "<xf numFmtId=\"168\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" readingOrder=\"2\"/></xf>" // 9 totals number
                    + "<xf numFmtId=\"166\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" readingOrder=\"2\"/></xf>" // 10 totals duration
                    + "<xf numFmtId=\"167\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 11 money body
                    + "<xf numFmtId=\"167\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"top\" readingOrder=\"2\"/></xf>" // 12 money formula
                    + "<xf numFmtId=\"167\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyNumberFormat=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" readingOrder=\"2\"/></xf>" // 13 money totals
                    + "</cellXfs>"
                    + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                    + "</styleSheet>";

    private static int width(String v) {
        if (v == null) return 0;
        int n = 0;
        for (int i = 0; i < v.length(); i++) n += v.charAt(i) < 0x0600 ? 1 : 2;
        return Math.max(0, Math.min(60, n));
    }

    /** ورقة الإعدادات: كل ثابت في خانة، والمعادلات بتشاور عليها. */
    private static String settingsSheet(TableParser.Table t) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<dimension ref=\"A1:B").append(t.params.size() + 1).append("\"/>");
        sb.append("<sheetViews><sheetView rightToLeft=\"1\" workbookViewId=\"0\"/></sheetViews>");
        sb.append("<sheetFormatPr defaultRowHeight=\"18\"/>");
        sb.append("<cols><col min=\"1\" max=\"1\" width=\"26\" customWidth=\"1\"/>")
                .append("<col min=\"2\" max=\"2\" width=\"16\" customWidth=\"1\"/></cols>");
        sb.append("<sheetData>");
        sb.append("<row r=\"1\" ht=\"20\" customHeight=\"1\">");
        sb.append("<c r=\"A1\" s=\"1\" t=\"inlineStr\"><is><t>الإعداد</t></is></c>");
        sb.append("<c r=\"B1\" s=\"1\" t=\"inlineStr\"><is><t>القيمة</t></is></c>");
        sb.append("</row>");
        int r = 2;
        for (Sheet.Param p : t.params) {
            String v = p.value == null ? "" : p.value.trim();
            sb.append("<row r=\"").append(r).append("\">");
            sb.append("<c r=\"A").append(r).append("\" s=\"2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    .append(esc(p.name)).append("</t></is></c>");
            Double time = Sheet.timeFraction(v);
            Double num = Sheet.num(v);
            if (time != null && !v.matches("-?\\d+")) {
                sb.append("<c r=\"B").append(r).append("\" s=\"5\"><v>").append(time).append("</v></c>");
            } else if (num != null) {
                sb.append("<c r=\"B").append(r).append("\" s=\"3\"><v>").append(num).append("</v></c>");
            } else {
                sb.append("<c r=\"B").append(r).append("\" s=\"2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(esc(v)).append("</t></is></c>");
            }
            sb.append("</row>");
            r++;
        }
        sb.append("</sheetData><pageMargins left=\"0.4\" right=\"0.4\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>");
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static boolean isEmpty(List<String> r) {
        for (String v : r) if (v != null && !v.trim().isEmpty()) return false;
        return true;
    }

    /** نوع كل عمود: 0 نص، 1 رقم، 2 تاريخ، 3 وقت. */
    private static int[] columnTypes(List<List<String>> rows) {
        int cols = 0;
        for (List<String> r : rows) cols = Math.max(cols, r.size());
        int[] t = new int[Math.max(1, cols)];
        for (int c = 0; c < t.length; c++) {
            boolean date = true, time = true, num = true, any = false;
            for (List<String> r : rows) {
                String v = c < r.size() ? r.get(c) : "";
                if (v == null || v.trim().isEmpty()) continue;
                String s = v.trim();
                if (s.startsWith("=")) continue;
                any = true;
                if (Sheet.dateSerial(s) == null) date = false;
                if (Sheet.timeFraction(s) == null) time = false;
                if (Sheet.num(s) == null) num = false;
            }
            if (!any) t[c] = 0;
            else if (date) t[c] = 2;
            else if (time) t[c] = 3;
            else if (num) t[c] = 1;
            else t[c] = 0;
        }
        return t;
    }

    private static String row(int rowNum, List<String> cells, boolean header, int unused) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\"");
        if (header) sb.append(" ht=\"20\" customHeight=\"1\"");
        sb.append(">");
        for (int c = 0; c < cells.size(); c++) {
            sb.append("<c r=\"").append(col(c + 1)).append(rowNum)
                    .append("\" s=\"").append(header ? 1 : 2).append("\" t=\"inlineStr\">");
            sb.append("<is><t xml:space=\"preserve\">").append(esc(cells.get(c))).append("</t></is></c>");
        }
        sb.append("</row>");
        return sb.toString();
    }

    private static String dataRow(int rowNum, List<String> cells, int[] types, int tableRow, TableParser.Table t) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\">");
        for (int c = 0; c < cells.size(); c++) {
            String ref = col(c + 1) + rowNum;
            String v = cells.get(c) == null ? "" : cells.get(c).trim();
            Sheet.Spec spec = Sheet.specForColumn(t, c);
            boolean formulaCol = spec != null && (spec.expr != null || v.startsWith("="));
            if (formulaCol) {
                String f = spec.expr != null ? translate(spec.expr, rowNum, t) : v.replaceFirst("^=", "");
                if (f == null || f.isEmpty()) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"2\"/>");
                } else {
                    Double cached = spec.expr != null ? Sheet.evaluate(t, tableRow, spec) : null;
                    int fstyle = spec.duration ? 7
                            : (c < t.headers.size() && Sheet.isMoneyHeader(t.headers.get(c)) ? 12 : 6);
                    sb.append("<c r=\"").append(ref).append("\" s=\"").append(fstyle).append("\">");
                    sb.append("<f>").append(esc(f)).append("</f>");
                    if (cached != null) {
                        double cv = spec.duration ? cached / 24.0 : cached;
                        sb.append("<v>").append(cv).append("</v>");
                    }
                    sb.append("</c>");
                }
                continue;
            }
            int type = c < types.length ? types[c] : 0;
            boolean money = c < t.headers.size() && Sheet.isMoneyHeader(t.headers.get(c));
            if (type == 2) {
                Double serial = Sheet.dateSerial(v);
                if (serial != null) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"4\"><v>").append(serial).append("</v></c>");
                    continue;
                }
            } else if (type == 3) {
                Double fr = Sheet.timeFraction(v);
                if (fr != null) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"5\"><v>").append(fr).append("</v></c>");
                    continue;
                }
            } else if (type == 1) {
                Double n = Sheet.num(v);
                if (n != null) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"").append(money ? 11 : 3)
                            .append("\"><v>").append(n).append("</v></c>");
                    continue;
                }
            }
            if (v.isEmpty()) {
                sb.append("<c r=\"").append(ref).append("\" s=\"2\"/>");
            } else {
                sb.append("<c r=\"").append(ref).append("\" s=\"2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(esc(v)).append("</t></is></c>");
            }
        }
        sb.append("</row>");
        return sb.toString();
    }

    private static String totalsRow(int rowNum, List<String> cells, int[] types, int lastDataRow, TableParser.Table t) {
        StringBuilder sb = new StringBuilder();
        sb.append("<row r=\"").append(rowNum).append("\" ht=\"20\" customHeight=\"1\">");
        for (int c = 0; c < cells.size(); c++) {
            String ref = col(c + 1) + rowNum;
            String v = cells.get(c) == null ? "" : cells.get(c).trim();
            Sheet.Spec spec = Sheet.specForColumn(t, c);
            boolean numeric = spec != null || (c < types.length && types[c] == 1);
            if (numeric && lastDataRow >= 2) {
                String range = col(c + 1) + "2:" + col(c + 1) + lastDataRow;
                boolean moneyCol = c < t.headers.size() && Sheet.isMoneyHeader(t.headers.get(c));
                int style = spec != null && spec.duration ? 10 : (moneyCol ? 13 : 9);
                sb.append("<c r=\"").append(ref).append("\" s=\"").append(style).append("\"><f>SUM(")
                        .append(range).append(")</f></c>");
            } else if (v.isEmpty()) {
                sb.append("<c r=\"").append(ref).append("\" s=\"8\"/>");
            } else {
                sb.append("<c r=\"").append(ref).append("\" s=\"8\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(esc(v)).append("</t></is></c>");
            }
        }
        sb.append("</row>");
        return sb.toString();
    }

    /** [اسم العمود] → مرجع الخلية في نفس الصف. */
    static String translate(String expr, int rowNum, TableParser.Table t) {
        String e = expr;
        while (e.contains("[")) {
            int a = e.indexOf('[');
            int b = e.indexOf(']', a);
            if (b < 0) break;
            String name = e.substring(a + 1, b).trim();
            int ci = Sheet.columnIndex(t, name);
            if (ci >= 0) {
                e = e.substring(0, a) + col(ci + 1) + rowNum + e.substring(b + 1);
                continue;
            }
            int pi = Sheet.paramIndex(t, name);
            if (pi < 0) return null;
            e = e.substring(0, a) + SETTINGS_REF + (pi + 2) + e.substring(b + 1);
        }
        return e;
    }

    static final String SETTINGS_SHEET = "الإعدادات";
    static final String SETTINGS_REF = "'الإعدادات'!$B$";

    static boolean isNumber(String v) {
        if (v == null) return false;
        String s = v.trim();
        if (s.isEmpty() || s.length() > 18) return false;
        return s.matches("-?\\d+(\\.\\d+)?");
    }

    static String col(int n) {
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            int r = (n - 1) % 26;
            sb.insert(0, (char) ('A' + r));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    static String esc(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:
                    if (c == '\n' || c == '\t' || (c >= 0x20 && c != 0xFFFE && c != 0xFFFF)) {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes("UTF-8"));
        zip.closeEntry();
    }
}
