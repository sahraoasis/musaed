package android.content;
import java.io.File;
public class Context { public static final int MODE_PRIVATE = 0;
    public static File base = new File("/tmp/agenttest-files");
    public File getFilesDir() { if (!base.exists()) base.mkdirs(); return base; }
    private final java.util.HashMap<String, SharedPreferences> cache = new java.util.HashMap<>();
    public SharedPreferences getSharedPreferences(String name, int mode) {
        SharedPreferences p = cache.get(name);
        if (p == null) { p = new SharedPreferences(); cache.put(name, p); }
        return p;
    }
}
