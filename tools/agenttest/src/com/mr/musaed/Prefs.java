package com.mr.musaed;
import java.util.*;
public class Prefs {
    public final Map<String,String> keys = new HashMap<>();
    public final Map<String,String> models = new HashMap<>();
    public String def = "gemini";
    public Prefs(android.content.Context c) {}
    public String defaultProvider() { return def; }
    public String apiKey(String id) { return keys.containsKey(id) ? keys.get(id) : ""; }
    public boolean hasKey(String id) { return !apiKey(id).isEmpty(); }
    public String model(String id) { return models.containsKey(id) ? models.get(id) : "m-" + id; }
    public void setModel(String id, String m) { models.put(id, m); }
    public int aiTimeoutSec() { return 60; }
}
