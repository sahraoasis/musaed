package com.mr.musaed;
/** ستَب لتوليد الصور. */
public final class ImageGen {
    public static class Result { public boolean ok; public byte[] image; public String error = ""; }
    public static boolean fail = false;
    public static int calls = 0;
    public static Result generate(String prompt, int w, int h) {
        calls++;
        Result r = new Result();
        if (fail) { r.ok = false; r.error = "خدمة الصور مشغولة"; return r; }
        r.ok = true;
        r.image = new byte[4000];
        for (int i = 0; i < r.image.length; i++) r.image[i] = (byte) (i % 251);
        return r;
    }
}
