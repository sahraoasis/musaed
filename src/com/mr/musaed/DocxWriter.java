package com.mr.musaed;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** كاتب DOCX بسيط (zip + WordprocessingML) بالعربي RTL ومن غير مكتبات. */
public final class DocxWriter {

    private DocxWriter() {}

    public static byte[] build(String title, String body, TableParser.Table table) throws Exception {
        StringBuilder doc = new StringBuilder();
        doc.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        doc.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">");
        doc.append("<w:body>");
        if (title != null && !title.trim().isEmpty()) {
            doc.append(para(title, true));
        }
        if (table != null) {
            doc.append(tableXml(table));
        }
        String text = body == null ? "" : body;
        // لو الجدول موجود، منعرضوش تاني كنص
        if (table == null || text.trim().isEmpty()) {
            for (String line : text.split("\n", -1)) {
                doc.append(para(line, false));
            }
        } else if (!text.trim().isEmpty()) {
            doc.append(para("", false));
            doc.append(para("النص الأصلي:", true));
            for (String line : text.split("\n", -1)) doc.append(para(line, false));
        }
        doc.append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>"
                + "<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1134\"/>"
                + "</w:sectPr>");
        doc.append("</w:body></w:document>");

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bos);
        put(zip, "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                        + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                        + "</Types>");
        put(zip, "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                        + "</Relationships>");
        put(zip, "word/_rels/document.xml.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                        + "</Relationships>");
        put(zip, "word/styles.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                        + "<w:docDefaults><w:rPrDefault><w:rPr>"
                        + "<w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:cs=\"Arial\"/>"
                        + "<w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/>"
                        + "</w:rPr></w:rPrDefault></w:docDefaults>"
                        + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\">"
                        + "<w:name w:val=\"Normal\"/><w:pPr><w:bidi/></w:pPr></w:style>"
                        + "</w:styles>");
        put(zip, "word/document.xml", doc.toString());
        zip.close();
        return bos.toByteArray();
    }

    private static String para(String text, boolean bold) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:p><w:pPr><w:bidi/>");
        if (bold) sb.append("<w:spacing w:after=\"120\"/>");
        sb.append("</w:pPr><w:r><w:rPr><w:rtl/>");
        if (bold) sb.append("<w:b/><w:bCs/>");
        sb.append("</w:rPr><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
        return sb.toString();
    }

    private static String tableXml(TableParser.Table t) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:tbl><w:tblPr><w:bidiVisual/>");
        sb.append("<w:tblW w:w=\"0\" w:type=\"auto\"/><w:jc w:val=\"right\"/>");
        sb.append("<w:tblBorders>");
        for (String side : new String[]{"top", "left", "bottom", "right", "insideH", "insideV"}) {
            sb.append("<w:").append(side)
                    .append(" w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"999999\"/>");
        }
        sb.append("</w:tblBorders></w:tblPr>");
        sb.append("<w:tblGrid>");
        int cols = Math.max(1, t.cols());
        for (int i = 0; i < cols; i++) sb.append("<w:gridCol w:w=\"2000\"/>");
        sb.append("</w:tblGrid>");
        sb.append(row(t.headers, true));
        for (int i = 0; i < t.rows.size(); i++) {
            List<String> r = t.rows.get(i);
            List<String> out = new java.util.ArrayList<>();
            for (int c = 0; c < r.size(); c++) out.add(Sheet.display(t, i, c));
            sb.append(row(out, false));
        }
        sb.append("</w:tbl>");
        sb.append(para("", false));
        return sb.toString();
    }

    private static String row(List<String> cells, boolean header) {
        StringBuilder sb = new StringBuilder();
        sb.append("<w:tr>");
        for (String c : cells) {
            sb.append("<w:tc><w:tcPr><w:tcW w:w=\"2000\" w:type=\"dxa\"/></w:tcPr>");
            sb.append("<w:p><w:pPr><w:bidi/></w:pPr><w:r><w:rPr><w:rtl/>");
            if (header) sb.append("<w:b/><w:bCs/>");
            sb.append("</w:rPr><w:t xml:space=\"preserve\">").append(esc(c == null ? "" : c))
                    .append("</w:t></w:r></w:p></w:tc>");
        }
        sb.append("</w:tr>");
        return sb.toString();
    }

    static String esc(String s) {
        return XlsxWriter.esc(s);
    }

    private static void put(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes("UTF-8"));
        zip.closeEntry();
    }
}
