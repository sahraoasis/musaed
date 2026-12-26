package com.mr.musaed;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** المواقع اللي وضع المواقع بيفتحها + المواقع اللي المستخدم بيضيفها. */
public final class Sites {

    public static final class Site {
        public final String id;
        public final String name;
        public final String url;
        public final String domain;
        public final String glyph;
        public final int colorA;
        public final int colorB;
        public final boolean custom;

        public Site(String id, String name, String url, String domain, String glyph, int a, int b) {
            this(id, name, url, domain, glyph, a, b, false);
        }

        Site(String id, String name, String url, String domain, String glyph, int a, int b, boolean custom) {
            this.id = id;
            this.name = name;
            this.url = url;
            this.domain = domain;
            this.glyph = glyph;
            this.colorA = a;
            this.colorB = b;
            this.custom = custom;
        }
    }

    public static final Site[] ALL = new Site[]{
            new Site("gemini", "Gemini", "https://gemini.google.com/app", "gemini.google.com",
                    "✦", 0xFF4F7DF3, 0xFF8B5CF6),
            new Site("flow", "جوجل فلو — فيديو وصور", "https://flow.google.com/", "flow.google.com",
                    "▶", 0xFF4285F4, 0xFF7B61FF),
            new Site("chatgpt", "ChatGPT", "https://chatgpt.com/", "chatgpt.com",
                    "◎", 0xFF0B1220, 0xFF243044),
            new Site("claude", "Claude", "https://claude.ai/new", "claude.ai",
                    "✳", 0xFFD97757, 0xFFB85C3C),
            new Site("copilot", "Copilot", "https://copilot.microsoft.com/", "copilot.microsoft.com",
                    "◈", 0xFF2C6BF2, 0xFF59A1FF),
            new Site("deepseek", "DeepSeek", "https://chat.deepseek.com/", "chat.deepseek.com",
                    "D", 0xFF4D6BFE, 0xFF2B3FD1),
            new Site("grok", "Grok", "https://grok.com/", "grok.com",
                    "𝕏", 0xFF111827, 0xFF374151),
            new Site("perplexity", "Perplexity", "https://www.perplexity.ai/", "perplexity.ai",
                    "❖", 0xFF0F766E, 0xFF14B8A6),
            new Site("lechat", "Le Chat", "https://chat.mistral.ai/chat", "chat.mistral.ai",
                    "▲", 0xFFF97316, 0xFFEA580C),
            new Site("qwen", "Qwen", "https://chat.qwen.ai/", "chat.qwen.ai",
                    "Q", 0xFF6D28D9, 0xFF9333EA),
            new Site("meta", "Meta AI", "https://www.meta.ai/", "meta.ai",
                    "∞", 0xFF1D4ED8, 0xFF3B82F6),
            new Site("huggingchat", "HuggingChat", "https://huggingface.co/chat/", "huggingface.co",
                    "H", 0xFFFBBF24, 0xFFF59E0B)
    };

    private Sites() {}

    public static Site get(String id) {
        for (Site s : ALL) if (s.id.equals(id)) return s;
        return ALL[0];
    }

    /** المواقع المتاحة: الأساسية + اللي المستخدم ضافها. */
    public static List<Site> all(Prefs prefs) {
        List<Site> out = new ArrayList<>();
        for (Site s : ALL) out.add(s);
        if (prefs != null) out.addAll(prefs.customSites());
        return out;
    }

    public static Site find(Prefs prefs, String id) {
        for (Site s : all(prefs)) if (s.id.equals(id)) return s;
        return ALL[0];
    }

    /** موقع مخصص من اسم ورابط. */
    public static Site custom(String name, String url) {
        String u = url.trim();
        if (!u.startsWith("http")) u = "https://" + u;
        String domain = u.replaceFirst("^https?://", "").replaceFirst("/.*$", "");
        String label = name == null || name.trim().isEmpty() ? domain : name.trim();
        String g = label.isEmpty() ? "+" : label.substring(0, 1).toUpperCase();
        int hash = Math.abs(u.hashCode());
        int[][] palette = {{0xFF2D6CDF, 0xFF4F7DF3}, {0xFF0F766E, 0xFF14B8A6}, {0xFF7C3AED, 0xFF9333EA},
                {0xFFB45309, 0xFFF59E0B}, {0xFFBE123C, 0xFFF43F5E}};
        int[] c = palette[hash % palette.length];
        return new Site("custom_" + hash, label, u, domain, g, c[0], c[1], true);
    }
}
