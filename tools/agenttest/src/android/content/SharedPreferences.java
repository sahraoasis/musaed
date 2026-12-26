package android.content;
import java.util.*;
public class SharedPreferences {
    private final Map<String,String> map = new HashMap<>();
    public String getString(String k, String def) { return map.containsKey(k) ? map.get(k) : def; }
    public boolean getBoolean(String k, boolean def) { return map.containsKey(k) ? Boolean.parseBoolean(map.get(k)) : def; }
    public long getLong(String k, long def) { try { return map.containsKey(k) ? Long.parseLong(map.get(k)) : def; } catch (Exception e) { return def; } }
    public int getInt(String k, int def) { try { return map.containsKey(k) ? Integer.parseInt(map.get(k)) : def; } catch (Exception e) { return def; } }
    public Editor edit() { return new Editor(this); }
    public static class Editor {
        private final SharedPreferences p;
        Editor(SharedPreferences p) { this.p = p; }
        public Editor putString(String k, String v) { p.map.put(k, v); return this; }
        public Editor putBoolean(String k, boolean v) { p.map.put(k, String.valueOf(v)); return this; }
        public Editor putLong(String k, long v) { p.map.put(k, String.valueOf(v)); return this; }
        public Editor putInt(String k, int v) { p.map.put(k, String.valueOf(v)); return this; }
        public Editor remove(String k) { p.map.remove(k); return this; }
        public void apply() {}
    }
}
