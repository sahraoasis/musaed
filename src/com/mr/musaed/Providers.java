package com.mr.musaed;

/** مزودو الذكاء الاصطناعي. كلهم OpenAI-compatible ما عدا Gemini وله محوّل. */
public final class Providers {

    public static final class P {
        public final String id;
        public final String label;
        public final String url;
        public final String model;
        public final String keyUrl;
        public final boolean gemini;

        P(String id, String label, String url, String model, String keyUrl, boolean gemini) {
            this.id = id;
            this.label = label;
            this.url = url;
            this.model = model;
            this.keyUrl = keyUrl;
            this.gemini = gemini;
        }
    }

    public static final P[] ALL = new P[]{
            new P("gemini", "Gemini (Google)", "https://generativelanguage.googleapis.com/v1beta/models/",
                    "gemini-3.5-flash-lite", "https://aistudio.google.com/apikey", true),
            new P("groq", "Groq", "https://api.groq.com/openai/v1",
                    "llama-3.3-70b-versatile", "https://console.groq.com/keys", false),
            new P("openrouter", "OpenRouter", "https://openrouter.ai/api/v1",
                    "google/gemma-4-31b-it:free", "https://openrouter.ai/keys", false),
            new P("mistral", "Mistral", "https://api.mistral.ai/v1",
                    "mistral-small-latest", "https://console.mistral.ai/api-keys", false),
            new P("huggingface", "Hugging Face", "https://router.huggingface.co/v1",
                    "meta-llama/Llama-3.1-8B-Instruct", "https://huggingface.co/settings/tokens", false)
    };

    public static P get(String id) {
        for (P p : ALL) if (p.id.equals(id)) return p;
        return ALL[0];
    }

    private Providers() {}
}
