package com.mr.musaed;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** وضع الويب: يفتح الموقع بحساب المستخدم، يبعت السؤال ويرجّع الرد نصًا. */
public class WebAiActivity extends Activity {

    private Prefs prefs;
    private WebView web;
    private EditText input;
    private TextView status;
    private TextView replyText;
    private LinearLayout replyCard;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Runnable timeoutRun;
    private boolean waiting = false;

    private static final String[][] SITES = {
            {"chatgpt", "ChatGPT"},
            {"claude", "Claude"},
            {"copilot", "Copilot"},
            {"gemini", "Gemini"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        setContentView(buildUi());
        loadSite(prefs.webSite());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (web != null) {
                web.destroy();
                web = null;
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#FFFFFF"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        int ph = Ui.dp(this, 12);
        header.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 8));

        TextView back = tv("رجوع", 14f, Ui.color("#2D6CDF"), false);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        header.addView(back);

        TextView title = tv("وضع الويب", 17f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 8));
        title.setLayoutParams(tlp);
        header.addView(title);
        root.addView(header);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(ph, 0, ph, Ui.dp(this, 8));
        for (final String[] s : SITES) {
            final TextView tab = tv(s[1], 12f, Ui.color("#2D6CDF"), false);
            tab.setBackgroundResource(R.drawable.bg_chip);
            int p1 = Ui.dp(this, 10);
            tab.setPadding(p1, Ui.dp(this, 6), p1, Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            tab.setLayoutParams(lp);
            tab.setOnClickListener(v -> {
                prefs.setWebSite(s[0]);
                loadSite(s[0]);
            });
            tabs.addView(tab);
        }
        root.addView(tabs);

        status = tv("", 11.5f, Ui.color("#667085"), false);
        status.setPadding(ph, 0, ph, Ui.dp(this, 6));
        root.addView(status);

        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setMediaPlaybackRequiresUserGesture(true);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(), "MusaedBridge");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(web, wlp);

        replyCard = new LinearLayout(this);
        replyCard.setOrientation(LinearLayout.VERTICAL);
        replyCard.setBackgroundResource(R.drawable.bg_card);
        int cp = Ui.dp(this, 12);
        replyCard.setPadding(cp, cp, cp, cp);
        replyCard.setVisibility(View.GONE);

        LinearLayout rHead = new LinearLayout(this);
        rHead.setOrientation(LinearLayout.HORIZONTAL);
        rHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView rl = tv("الرد", 11.5f, Ui.color("#2D6CDF"), true);
        LinearLayout.LayoutParams rllp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rl.setLayoutParams(rllp);
        rHead.addView(rl);
        TextView copy = tv("نسخ", 11.5f, Ui.color("#2D6CDF"), false);
        copy.setBackgroundResource(R.drawable.bg_chip);
        copy.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        copy.setOnClickListener(v -> Ui.copy(this, replyText.getText().toString()));
        rHead.addView(copy);
        replyCard.addView(rHead);

        replyText = tv("", 13.5f, Ui.color("#101828"), false);
        replyText.setTextIsSelectable(true);
        replyText.setPadding(0, Ui.dp(this, 6), 0, 0);
        replyCard.addView(replyText);
        root.addView(replyCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 8));

        input = new EditText(this);
        input.setHint("اكتب سؤالك هنا وابعته");
        input.setTextSize(14f);
        input.setTextColor(Ui.color("#101828"));
        input.setHintTextColor(Ui.color("#98A2B3"));
        input.setBackgroundResource(R.drawable.bg_input);
        int ip = Ui.dp(this, 14);
        input.setPadding(ip, Ui.dp(this, 10), ip, Ui.dp(this, 10));
        input.setSingleLine(true);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(input, ilp);

        TextView send = tv("إرسال", 13f, 0xFFFFFFFF, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.round(Ui.color("#2D6CDF"), 14f, this));
        send.setPadding(Ui.dp(this, 16), Ui.dp(this, 11), Ui.dp(this, 16), Ui.dp(this, 11));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMarginStart(Ui.dp(this, 8));
        send.setLayoutParams(slp);
        send.setOnClickListener(v -> sendQuestion());
        bar.addView(send);
        root.addView(bar);

        return root;
    }

    private void loadSite(String id) {
        if (web == null) return;
        waiting = false;
        hideReply();
        String url;
        switch (id) {
            case "claude": url = "https://claude.ai/new"; break;
            case "copilot": url = "https://copilot.microsoft.com/"; break;
            case "gemini": url = "https://gemini.google.com/app"; break;
            default: url = "https://chatgpt.com/"; break;
        }
        status.setText("بفتح الصفحة… سجّل دخولك لو مطلوب.");
        web.loadUrl(url);
    }

    private String[] config(String id) {
        switch (id) {
            case "claude":
                return new String[]{
                        "div[contenteditable=\"true\"].ProseMirror|div[contenteditable=\"true\"]|textarea",
                        "button[aria-label=\"Send message\"]|button[aria-label*=\"Send\"]|button[type=\"submit\"]",
                        "div.font-claude-message|div[data-testid=\"chat-message-content\"]|div.prose"};
            case "copilot":
                return new String[]{
                        "textarea#userInput|textarea|div[contenteditable=\"true\"]",
                        "button[aria-label*=\"Submit\"]|button[aria-label*=\"Send\"]|button[type=\"submit\"]",
                        "div[data-content=\"ai-message\"]|div.ac-textBlock|div[data-testid=\"ai-message\"]"};
            case "gemini":
                return new String[]{
                        "rich-textarea div[contenteditable=\"true\"]|div[contenteditable=\"true\"]|textarea",
                        "button[aria-label*=\"Send\"]|button.send-button|button[type=\"submit\"]",
                        "model-response|message-content|div.model-response-text"};
            default:
                return new String[]{
                        "#prompt-textarea|div[contenteditable=\"true\"]|textarea",
                        "button[data-testid=\"send-button\"]|button[aria-label*=\"Send\"]|button[type=\"submit\"]",
                        "div[data-message-author-role=\"assistant\"]|div.markdown"};
        }
    }

    private void sendQuestion() {
        String q = input.getText().toString().trim();
        if (q.isEmpty()) {
            Ui.toast(this, "اكتب السؤال الأول");
            return;
        }
        if (web == null) return;
        input.setText("");
        hideReply();
        waiting = true;
        status.setText("ببعت السؤال…");
        String[] cfg = config(prefs.webSite());
        String js = buildJs(q, cfg);
        web.evaluateJavascript(js, null);
        if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
        timeoutRun = () -> {
            if (waiting) {
                waiting = false;
                status.setText("الرد متأخر — جرّب تاني أو انسخه من الصفحة.");
            }
        };
        ui.postDelayed(timeoutRun, 100000);
    }

    private String buildJs(String text, String[] cfg) {
        try {
            JSONObject o = new JSONObject();
            o.put("text", text);
            o.put("input", split(cfg[0]));
            o.put("send", split(cfg[1]));
            o.put("resp", cfg[2]);
            String cfgJson = o.toString();
            return "(function(){var cfg=" + cfgJson + ";"
                    + "function pick(a){for(var i=0;i<a.length;i++){var e=document.querySelector(a[i]);if(e)return e;}return null;}"
                    + "var inp=pick(cfg.input);"
                    + "if(!inp){MusaedBridge.fail('مش لاقي خانة الكتابة — سجّل دخول الأول أو افتح محادثة جديدة.');return;}"
                    + "inp.focus();"
                    + "try{"
                    + "if(inp.tagName==='TEXTAREA'){var d=Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype,'value');d.set.call(inp,cfg.text);inp.dispatchEvent(new Event('input',{bubbles:true}));}"
                    + "else{document.execCommand('insertText',false,cfg.text);if(!inp.innerText||inp.innerText.trim()===''){inp.innerText=cfg.text;inp.dispatchEvent(new Event('input',{bubbles:true}));}}"
                    + "}catch(e){}"
                    + "var base=document.querySelectorAll(cfg.resp).length;"
                    + "setTimeout(function(){"
                    + "var b=pick(cfg.send);"
                    + "if(b){b.click();}else{inp.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true}));}"
                    + "var tries=0,last='',stable=0;"
                    + "var iv=setInterval(function(){"
                    + "tries++;"
                    + "var n=document.querySelectorAll(cfg.resp);"
                    + "if(n.length>base){var t=(n[n.length-1].innerText||'').trim();"
                    + "if(t.length>0){if(t===last){stable++;}else{stable=0;last=t;}"
                    + "if(stable>=2){clearInterval(iv);MusaedBridge.ok(t);return;}}}"
                    + "if(tries>110){clearInterval(iv);MusaedBridge.fail('مش قادر أقرأ الرد — انسخه من الصفحة.');}"
                    + "},900);},800);})();";
        } catch (Exception e) {
            return "";
        }
    }

    private JSONArray split(String s) {
        JSONArray a = new JSONArray();
        for (String p : s.split("\\|")) {
            if (!p.trim().isEmpty()) a.put(p.trim());
        }
        return a;
    }

    private void showReply(String text) {
        replyCard.setVisibility(View.VISIBLE);
        replyText.setText(text);
    }

    private void hideReply() {
        replyCard.setVisibility(View.GONE);
        replyText.setText("");
    }

    public class Bridge {
        @JavascriptInterface
        public void ok(final String text) {
            ui.post(() -> {
                waiting = false;
                if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
                status.setText("وصل الرد ✓");
                showReply(text);
                History.add(WebAiActivity.this, "وضع الويب (" + prefs.webSite() + ")", text);
            });
        }

        @JavascriptInterface
        public void fail(final String message) {
            ui.post(() -> {
                waiting = false;
                if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
                status.setText(message);
            });
        }
    }
}
