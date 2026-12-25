package com.mr.musaed;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.List;

/** فهرس التطبيقات المثبتة للبحث بالاسم العربي/الإنجليزي. */
public final class AppIndex {

    public static class App {
        public String label;
        public String pkg;
    }

    private static List<App> cache = null;

    private AppIndex() {}

    public static List<App> all(Context c) {
        if (cache != null) return cache;
        List<App> out = new ArrayList<>();
        try {
            PackageManager pm = c.getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
            for (ResolveInfo ri : ris) {
                App a = new App();
                a.label = ri.loadLabel(pm).toString();
                a.pkg = ri.activityInfo.packageName;
                out.add(a);
            }
        } catch (Exception ignored) {
        }
        cache = out;
        return out;
    }

    public static App find(Context c, String query) {
        String q = Commands.norm(query);
        if (q.isEmpty()) return null;
        List<App> apps = all(c);
        for (App a : apps) {
            if (Commands.norm(a.label).equals(q)) return a;
        }
        for (App a : apps) {
            String l = Commands.norm(a.label);
            if (l.startsWith(q) || l.contains(q)) return a;
        }
        for (App a : apps) {
            String p = a.pkg.toLowerCase();
            if (p.contains(q.replace(' ', '.')) || p.endsWith("." + q.replace(" ", ""))) return a;
        }
        return null;
    }

    public static boolean launch(Context c, App a) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(a.pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
