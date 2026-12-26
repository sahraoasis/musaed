package com.mr.musaed;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** الأعياد الرسمية الثابتة في مصر (التواريخ الميلادية). الأعياد الإسلامية بتتغير سنويًا. */
public final class Holidays {

    public static class Item {
        public String name = "";
        public Date date = new Date();
        public int daysLeft;
    }

    private static final String[][] FIXED = {
            {"عيد الميلاد المجيد", "01-07"},
            {"عيد الشرطة وثورة ٢٥ يناير", "01-25"},
            {"عيد تحرير سيناء", "04-25"},
            {"عيد العمال", "05-01"},
            {"ثورة ٣٠ يونيو", "06-30"},
            {"عيد الثورة", "07-23"},
            {"عيد القوات المسلحة", "10-06"}
    };

    private Holidays() {}

    /** أقرب عيد ثابت جاي من النهاردة. */
    public static Item next() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        Item best = null;
        int year = today.get(Calendar.YEAR);
        for (int y = year; y <= year + 1; y++) {
            for (String[] row : FIXED) {
                String[] md = row[1].split("-");
                Calendar c = Calendar.getInstance();
                c.clear();
                c.set(y, Integer.parseInt(md[0]) - 1, Integer.parseInt(md[1]));
                long diff = c.getTimeInMillis() - today.getTimeInMillis();
                if (diff < 0) continue;
                int days = (int) Math.round(diff / 86400000.0);
                if (best == null || days < best.daysLeft) {
                    Item it = new Item();
                    it.name = row[0];
                    it.date = c.getTime();
                    it.daysLeft = days;
                    best = it;
                }
            }
            if (best != null) break;
        }
        return best;
    }

    public static String when(Item it) {
        if (it == null) return "";
        String d = new SimpleDateFormat("d MMMM", new Locale("ar")).format(it.date);
        if (it.daysLeft == 0) return d + " · النهاردة";
        if (it.daysLeft == 1) return d + " · بكرة";
        return d + " · بعد " + it.daysLeft + " يوم";
    }
}
