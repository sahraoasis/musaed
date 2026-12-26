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
            {"gemini", "Gemini"},
            {"chatgpt", "ChatGPT"},
            {"claude", "Claude"},
            {"copilot", "Copilot"},
            {"deepseek", "DeepSeek"}
    };

    /** مضيفات إعلانات وتتبع بنقطعها — الصفحة بتبقى أسرع وأنضف. */
    private static final String[] BLOCKED = {
            "doubleclick.net", "googlesyndication.com", "google-analytics.com", "googletagmanager.com",
            "googletagservices.com", "adservice.google", "adsystem.com", "amazon-adsystem.com",
            "facebook.net", "connect.facebook", "scorecardresearch.com", "hotjar.com", "criteo.com",
            "criteo.net", "taboola.com", "outbrain.com", "quantserve.com", "rubiconproject.com",
            "pubmatic.com", "casalemedia.com", "adnxs.com", "moatads.com", "adsafeprotected.com",
            "bluekai.com", "demdex.net", "branch.io", "appsflyer.com", "adjust.com", "newrelic.com",
            "bugsnag.com", "sentry.io", "fullstory.com", "mixpanel.com", "segment.io", "amplitude.com"
    };

    private Speech speech;
    private TextView micBtn;
    private TextView desktopBtn;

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
    protected void onPause() {
        super.onPause();
        try {
            CookieManager.getInstance().flush();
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

        desktopBtn = tv("سطح المكتب", 11.5f, Ui.color("#2D6CDF"), false);
        desktopBtn.setBackgroundResource(R.drawable.bg_chip);
        desktopBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        desktopBtn.setOnClickListener(v -> {
            prefs.setWebDesktop(!prefs.webDesktop());
            applyDesktop();
            if (web != null) web.reload();
            updateDesktopBtn();
        });
        header.addView(desktopBtn);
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
        applyDesktop();
        web.setWebViewClient(new WebViewClient() {
            @Override
            public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, android.webkit.WebResourceRequest req) {
                try {
                    String host = req.getUrl().getHost();
                    if (host != null) {
                        String h = host.toLowerCase();
                        for (String b : BLOCKED) {
                            if (h.equals(b) || h.endsWith("." + b)) {
                                return new android.webkit.WebResourceResponse("text/plain", "utf-8",
                                        new java.io.ByteArrayInputStream(new byte[0]));
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
            }
        });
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
        TextView readAgain = tv("اقرأ من الصفحة", 11.5f, Ui.color("#2D6CDF"), false);
        readAgain.setBackgroundResource(R.drawable.bg_chip);
        readAgain.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        LinearLayout.LayoutParams ralp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ralp.setMarginStart(Ui.dp(this, 8));
        readAgain.setLayoutParams(ralp);
        readAgain.setOnClickListener(v -> readPageReply());
        rHead.addView(readAgain);
        replyCard.addView(rHead);

        replyText = tv("", 13.5f, Ui.color("#101828"), false);
        replyText.setTextIsSelectable(true);
        replyText.setPadding(0, Ui.dp(this, 6), 0, 0);
        replyCard.addView(replyText);

        LinearLayout rActions = new LinearLayout(this);
        rActions.setOrientation(LinearLayout.HORIZONTAL);
        rActions.setPadding(0, Ui.dp(this, 8), 0, 0);

        TextView toFile = tv("حوّل الرد لملف", 11.5f, 0xFFFFFFFF, true);
        toFile.setGravity(Gravity.CENTER);
        toFile.setBackground(Ui.round(Ui.color("#2D6CDF"), 12f, this));
        toFile.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        toFile.setOnClickListener(v -> convertReplyToFile());
        rActions.addView(toFile);

        TextView paste = tv("الصق رد يدوي", 11.5f, Ui.color("#2D6CDF"), false);
        paste.setBackgroundResource(R.drawable.bg_chip);
        paste.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMarginStart(Ui.dp(this, 8));
        paste.setLayoutParams(plp);
        paste.setOnClickListener(v -> askPasteReply());
        rActions.addView(paste);
        replyCard.addView(rActions);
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

        micBtn = tv("🎤", 15f, 0xFFFFFFFF, true);
        micBtn.setGravity(Gravity.CENTER);
        micBtn.setBackground(Ui.round(Ui.color("#8B5CF6"), 14f, this));
        micBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.setMarginStart(Ui.dp(this, 8));
        micBtn.setLayoutParams(mlp);
        micBtn.setOnClickListener(v -> startVoice());
        bar.addView(micBtn);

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
            case "deepseek": url = "https://chat.deepseek.com/"; break;
            default: url = "https://chatgpt.com/"; break;
        }
        status.setText("بفتح الصفحة… سجّل دخولك لو مطلوب.");
        web.loadUrl(url);
    }

    private String[] config(String id) {
        switch (id) {
            case "deepseek":
                return new String[]{
                        "textarea#chat-input|textarea|div[contenteditable=\"true\"]",
                        "div[role=\"button\"][aria-disabled=\"false\"]|button[type=\"submit\"]|div[class*=\"send\"]",
                        "div.ds-markdown|div[class*=\"markdown\"]"};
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


    /** سطح المكتب: UA للكمبيوتر + عرض أوسع، والمفضلة محفوظة. */
    private void applyDesktop() {
        if (web == null) return;
        WebSettings ws = web.getSettings();
        if (prefs.webDesktop()) {
            ws.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0 Safari/537.36");
            ws.setUseWideViewPort(true);
            ws.setLoadWithOverviewMode(true);
            ws.setSupportZoom(true);
            ws.setBuiltInZoomControls(true);
            ws.setDisplayZoomControls(false);
        } else {
            ws.setUserAgentString(null);
            ws.setUseWideViewPort(true);
            ws.setLoadWithOverviewMode(true);
        }
        updateDesktopBtn();
    }

    private void updateDesktopBtn() {
        if (desktopBtn == null) return;
        desktopBtn.setText(prefs.webDesktop() ? "سطح المكتب ✓" : "سطح المكتب");
    }

    /** صوت جوه الموقع: نتكلم → النص يتكتب في خانة الموقع ويتبعت. */
    private void startVoice() {
        if (speech == null) {
            speech = new Speech(this, new Speech.Callback() {
                @Override
                public void onPartial(String text) {
                    if (status != null) status.setText("بيسمع: " + text);
                }

                @Override
                public void onFinal(String text) {
                    if (text == null || text.trim().isEmpty()) return;
                    input.setText(text.trim());
                    sendQuestion();
                }

                @Override
                public void onError(String message) {
                    if (status != null) status.setText(message);
                }

                @Override
                public void onEnd() {
                    if (micBtn != null) micBtn.setText("🎤");
                }
            });
        }
        if (speech.isBusy()) {
            speech.stop();
            return;
        }
        if (!speech.available()) {
            Ui.toast(this, "الموبايل مفيهوش محرك تعرف صوتي عربي");
            return;
        }
        micBtn.setText("…");
        status.setText("اتكلم دلوقتي");
        speech.start();
    }

    /** يقرأ آخر رد من الصفحة المفتوحة ويحطه في الكارت. */
    private void readPageReply() {
        if (web == null) return;
        String[] cfg = config(prefs.webSite());
        try {
            JSONArray sel = split(cfg[2]);
            String js = "(function(){var s=" + sel.toString() + ";"
                    + "var best='';"
                    + "for(var i=0;i<s.length;i++){var n=document.querySelectorAll(s[i]);"
                    + "if(n.length){var t=(n[n.length-1].innerText||'').trim();if(t.length>best.length)best=t;}}"
                    + "if(!best){var arts=document.querySelectorAll('article,main');"
                    + "if(arts.length){var t2=(arts[arts.length-1].innerText||'').trim();if(t2)best=t2;}}"
                    + "if(!best){MusaedBridge.fail('مش لاقي رد في الصفحة — انسخه والصقه بـ«الصق رد يدوي».');return;}"
                    + "MusaedBridge.ok(best);})();";
            web.evaluateJavascript(js, null);
        } catch (Exception ignored) {
        }
    }

    private void askPasteReply() {
        final EditText box = new EditText(this);
        box.setHint("الصق الرد هنا");
        box.setTextSize(13f);
        box.setMinLines(4);
        box.setBackgroundResource(R.drawable.bg_input);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        new android.app.AlertDialog.Builder(this)
                .setTitle("الصق الرد من الصفحة")
                .setView(box)
                .setPositiveButton("تم", (d, w) -> {
                    String t = box.getText().toString().trim();
                    if (!t.isEmpty()) showReply(t);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    /** يحوّل الرد لملف: Excel لو فيه جدول، أو Word/PDF/TXT. */
    private void convertReplyToFile() {
        String text = replyText.getText().toString().trim();
        if (text.isEmpty()) {
            readPageReply();
            Ui.toast(this, "بقرأ الرد من الصفحة… لو مظهرش الصقه يدوي.");
            return;
        }
        TableParser.Table t = TableParser.detect(text);
        java.util.List<String> labels = new java.util.ArrayList<>();
        if (t != null) {
            labels.add("Excel (xlsx)");
            labels.add("CSV");
            labels.add("Word (docx)");
        }
        labels.add("PDF");
        labels.add("TXT");
        Ui.choose(this, t != null ? "حوّل الجدول لملف" : "حوّل الرد لملف", labels, which -> {
            String choice = labels.get(which);
            try {
                byte[] data;
                String name;
                String mime;
                if (choice.startsWith("Excel")) {
                    name = Exports.safeName("musaed-web", "xlsx");
                    mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                    Sheet.apply(t, "");
                    data = XlsxWriter.build(t);
                } else if (choice.equals("CSV")) {
                    name = Exports.safeName("musaed-web", "csv");
                    mime = "text/csv";
                    Sheet.apply(t, "");
                    data = Exports.csvBytes(t);
                } else if (choice.startsWith("Word")) {
                    name = Exports.safeName("musaed-web", "docx");
                    mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                    Sheet.apply(t, "");
                    data = DocxWriter.build("مساعدي", text, t);
                } else if (choice.equals("PDF")) {
                    name = Exports.safeName("musaed-web", "pdf");
                    mime = "application/pdf";
                    data = t != null ? Exports.pdfTableBytes("مساعدي", t) : Exports.pdfBytes("مساعدي", text);
                } else {
                    name = Exports.safeName("musaed-web", "txt");
                    mime = "text/plain";
                    data = text.getBytes("UTF-8");
                }
                Exports.Saved saved = Exports.saveBytes(this, name, mime, data);
                Ui.toast(this, "اتحفظ في التنزيلات: " + saved.name);
                try {
                    android.net.Uri u = Exports.stageForShare(this, name, data);
                    Exports.share(this, u, mime, "ملف من مساعدي");
                } catch (Exception ignored) {
                }
            } catch (Exception e) {
                Ui.toast(this, "مش قادر أحفظ: " + e.getClass().getSimpleName());
            }
        });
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