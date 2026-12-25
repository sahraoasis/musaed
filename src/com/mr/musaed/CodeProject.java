package com.mr.musaed;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** يجمّع بلوكات الكود من آخر رد في zip جاهز للبناء. */
public final class CodeProject {

    public static class Result {
        public byte[] zip;
        public List<String> files = new ArrayList<>();
    }

    private CodeProject() {}

    public static Result build(String replyText) throws Exception {
        Result r = new Result();
        List<CodeBlocks.Block> blocks = CodeBlocks.extract(replyText);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bos);

        StringBuilder readme = new StringBuilder();
        readme.append("مشروع من «مساعدي»\n");
        readme.append("================\n\n");
        readme.append("الملفات:\n");
        int i = 0;
        for (CodeBlocks.Block b : blocks) {
            i++;
            String name = "file" + i + "." + b.ext;
            b.fileName = name;
            r.files.add(name);
            readme.append("- ").append(name).append(b.lang.isEmpty() ? "" : ("  (" + b.lang + ")"))
                    .append('\n');
            put(zip, name, b.code);
        }
        readme.append("\nالنص الأصلي للرد:\n----------------\n");
        readme.append(replyText == null ? "" : replyText);
        put(zip, "README.txt", readme.toString());
        put(zip, "reply.md", replyText == null ? "" : replyText);
        r.files.add("README.txt");
        r.files.add("reply.md");
        zip.close();
        r.zip = bos.toByteArray();
        return r;
    }

    public static boolean hasCode(String replyText) {
        return !CodeBlocks.extract(replyText).isEmpty();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write((content == null ? "" : content).getBytes("UTF-8"));
        zip.closeEntry();
    }
}
