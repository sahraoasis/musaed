package com.mr.musaed;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.PopupMenu;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** وضع المواقع: الموقع نفسه جوه التطبيق + مايك + تحويل الرد لملف. */
public class WebAiActivity extends Activity {

    private Prefs prefs;
    private WebView web;
    private TextView status;
    private TextView micBtn;
    private TextView titleView;
    private Sites.Site site;
    private Speech speech;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Runnable timeoutRun;
    private boolean waiting = false;
    private boolean pendingConvert = false;

    /** مضيفات إعلانات وتتبع بنقطعها. */
    private static final String[] BLOCKED = {
            "doubleclick.net", "googlesyndication.com", "google-analytics.com", "googletagmanager.com",
            "googletagservices.com", "adservice.google", "adsystem.com", "amazon-adsystem.com",
            "facebook.net", "connect.facebook", "scorecardresearch.com", "hotjar.com", "criteo.com",
            "criteo.net", "taboola.com", "outbrain.com", "quantserve.com", "rubiconproject.com",
            "pubmatic.com", "casalemedia.com", "adnxs.com", "moatads.com", "adsafeprotected.com",
            "bluekai.com", "demdex.net", "branch.io", "appsflyer.com", "adjust.com", "newrelic.com",
            "bugsnag.com", "sentry.io", "fullstory.com", "mixpanel.com", "segment.io", "amplitude.com"
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        site = Sites.find(prefs, prefs.webSite());
        setContentView(buildUi());
        web.loadUrl(site.url);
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
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (web != null) web.destroy();
        } catch (Exception ignored) {
        }
        web = null;
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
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

        // ---- شريط علوي: رجوع + لوجو واسم الموقع + قائمة ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(Ui.color("#FFFFFF"));
        int ph = Ui.dp(this, 14);
        top.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 12));
        top.setElevation(Ui.dp(this, 2));

        TextView back = tv("›", 22f, Ui.color("#2D6CDF"), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.HORIZONTAL);
        center.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        center.setLayoutParams(clp);

        TextView logo = tv(site.glyph, 14f, 0xFFFFFFFF, true);
        logo.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{site.colorA, site.colorB});
        g.setCornerRadius(Ui.dp(this, 10));
        logo.setBackground(g);
        center.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));

        titleView = tv(site.name, 15f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(Ui.dp(this, 8));
        titleView.setLayoutParams(tlp);
        center.addView(titleView);
        top.addView(center);

        TextView menuBtn = tv("⋮", 20f, Ui.color("#2D6CDF"), false);
        menuBtn.setGravity(Gravity.CENTER);
        menuBtn.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        menuBtn.setOnClickListener(this::showMenu);
        top.addView(menuBtn, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        root.addView(top);

        // ---- شريط حالة صغير ----
        status = tv("", 11f, Ui.color("#667085"), false);
        status.setPadding(ph, Ui.dp(this, 5), ph, Ui.dp(this, 5));
        status.setBackgroundColor(Ui.color("#FFFFFF"));
        root.addView(status);

        // ---- الويب ----
        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        ws.setMediaPlaybackRequiresUserGesture(true);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(), "MusaedBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,
                                                                            android.webkit.WebResourceRequest req) {
                if (!prefs.webAds()) return null;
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
                status.setText("جاهز — اتكلم أو اكتب في الموقع");
                try {
                    CookieManager.getInstance().flush();
                } catch (Exception ignored) {
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        applyDesktop();
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- شريط سفلي: مايك + تحويل الرد لملف ----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.color("#FFFFFF"));
        bar.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        bar.setElevation(Ui.dp(this, 8));

        micBtn = tv("", 16f, 0xFFFFFFFF, true);
        micBtn.setGravity(Gravity.CENTER);
        GradientDrawable mg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF8B5CF6, 0xFF4F7DF3});
        mg.setCornerRadius(Ui.dp(this, 18));
        try {
            android.graphics.drawable.Drawable icon = getDrawable(R.drawable.ic_mic_white);
            int side = Ui.dp(this, 24);
            int inset = Ui.dp(this, 15);
            icon.setBounds(0, 0, side, side);
            android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{
                            mg, new android.graphics.drawable.InsetDrawable(icon, inset, inset, inset, inset)});
            micBtn.setBackground(ld);
        } catch (Exception e) {
            micBtn.setBackground(mg);
            micBtn.setText("🎙");
        }
        micBtn.setOnClickListener(v -> startVoice());
        bar.addView(micBtn, new LinearLayout.LayoutParams(Ui.dp(this, 54), Ui.dp(this, 54)));

        TextView convert = tv("حوّل الرد لملف", 14f, 0xFFFFFFFF, true);
        convert.setGravity(Gravity.CENTER);
        convert.setBackground(Ui.round(Ui.color("#2D6CDF"), 18f, this));
        LinearLayout.LayoutParams cvlp = new LinearLayout.LayoutParams(0,
                Ui.dp(this, 54), 1f);
        cvlp.setMarginStart(Ui.dp(this, 10));
        convert.setLayoutParams(cvlp);
        convert.setOnClickListener(v -> convertReplyToFile());
        bar.addView(convert);
        root.addView(bar);
        return root;
    }

    private void showMenu(View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        m.getMenu().add(0, 1, 0, prefs.webDesktop() ? "وضع سطح المكتب ✓" : "وضع سطح المكتب");
        m.getMenu().add(0, 2, 1, prefs.webAds() ? "حجب الإعلانات ✓" : "حجب الإعلانات");
        m.getMenu().add(0, 3, 2, "إعادة تحميل");
        m.getMenu().add(0, 4, 3, "نسخ الرابط");
        m.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    prefs.setWebDesktop(!prefs.webDesktop());
                    applyDesktop();
                    web.reload();
                    return true;
                case 2:
                    prefs.setWebAds(!prefs.webAds());
                    web.reload();
                    Ui.toast(this, prefs.webAds() ? "حجب الإعلانات شغال" : "حجب الإعلانات مقفول");
                    return true;
                case 3:
                    web.reload();
                    return true;
                case 4:
                    try {
                        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        cb.setPrimaryClip(ClipData.newPlainText("url", web.getUrl()));
                        Ui.toast(this, "اتنسخ الرابط");
                    } catch (Exception ignored) {
                    }
                    return true;
                default:
                    return false;
            }
        });
        m.show();
    }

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
    }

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
                    sendToSite(text);
                }

                @Override
                public void onError(String message) {
                    if (status != null) status.setText(message);
                }

                @Override
                public void onEnd() {
                    if (status != null) status.setText("جاهز");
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
        status.setText("اتكلم دلوقتي…");
        speech.start();
    }

    /** يكتب الكلام في خانة الموقع ويبعته. */
    private void sendToSite(String text) {
        String q = text == null ? "" : text.trim();
        if (q.isEmpty()) return;
        waiting = true;
        status.setText("ببعت الكلام للموقع…");
        web.evaluateJavascript(buildJs(q), null);
        if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
        timeoutRun = () -> {
            if (waiting) {
                waiting = false;
                status.setText("مش لاقي خانة الكتابة — اضغط على خانة الموقع الأول");
            }
        };
        ui.postDelayed(timeoutRun, 8000);
    }

    private String[] cfg() {
        switch (site.id) {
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
            case "deepseek":
                return new String[]{
                        "textarea#chat-input|textarea|div[contenteditable=\"true\"]",
                        "div[role=\"button\"][aria-disabled=\"false\"]|button[type=\"submit\"]",
                        "div.ds-markdown|div[class*=\"markdown\"]"};
            case "gemini":
                return new String[]{
                        "rich-textarea div[contenteditable=\"true\"]|div[contenteditable=\"true\"]|textarea",
                        "button[aria-label*=\"Send\"]|button.send-button|button[type=\"submit\"]",
                        "model-response|message-content|div.model-response-text"};
            default:
                return new String[]{
                        "#prompt-textarea|textarea|div[contenteditable=\"true\"]",
                        "button[data-testid=\"send-button\"]|button[aria-label*=\"Send\"]|button[type=\"submit\"]",
                        "div[data-message-author-role=\"assistant\"]|div.markdown"};
        }
    }

    private String buildJs(String text) {
        try {
            JSONObject o = new JSONObject();
            o.put("text", text);
            o.put("input", split(cfg()[0]));
            o.put("send", split(cfg()[1]));
            return "(function(){var cfg=" + o.toString() + ";"
                    + "function pick(a){for(var i=0;i<a.length;i++){var e=document.querySelector(a[i]);if(e)return e;}return null;}"
                    + "var inp=pick(cfg.input);"
                    + "if(!inp){MusaedBridge.fail('مش لاقي خانة الكتابة — سجّل دخول أو افتح محادثة جديدة.');return;}"
                    + "inp.focus();"
                    + "try{"
                    + "if(inp.tagName==='TEXTAREA'){var d=Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype,'value');d.set.call(inp,cfg.text);inp.dispatchEvent(new Event('input',{bubbles:true}));}"
                    + "else{document.execCommand('insertText',false,cfg.text);if(!inp.innerText||inp.innerText.trim()===''){inp.innerText=cfg.text;inp.dispatchEvent(new Event('input',{bubbles:true}));}}"
                    + "}catch(e){}"
                    + "setTimeout(function(){var b=pick(cfg.send);"
                    + "if(b){b.click();}else{inp.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true}));}"
                    + "MusaedBridge.ok('sent');},600);})();";
        } catch (Exception e) {
            return "";
        }
    }

    private JSONArray split(String s) {
        JSONArray a = new JSONArray();
        for (String p : s.split("\\|")) if (!p.trim().isEmpty()) a.put(p.trim());
        return a;
    }

    /** يقرأ آخر رد من الصفحة. */
    private void readPageReply(boolean thenConvert) {
        pendingConvert = thenConvert;
        status.setText("بقرأ الرد من الصفحة…");
        try {
            JSONArray sel = split(cfg()[2]);
            String js = "(function(){var s=" + sel.toString() + ";var best='';"
                    + "for(var i=0;i<s.length;i++){var n=document.querySelectorAll(s[i]);"
                    + "if(n.length){var t=(n[n.length-1].innerText||'').trim();if(t.length>best.length)best=t;}}"
                    + "if(!best){var a=document.querySelectorAll('article,main');"
                    + "if(a.length){var t2=(a[a.length-1].innerText||'').trim();if(t2)best=t2;}}"
                    + "if(!best){MusaedBridge.fail('مش لاقي رد في الصفحة — الصقه يدوي.');return;}"
                    + "MusaedBridge.ok(best);})();";
            web.evaluateJavascript(js, null);
        } catch (Exception ignored) {
        }
    }

    private void convertReplyToFile() {
        readPageReply(true);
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
                    if (!t.isEmpty()) showSaveMenu(t);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSaveMenu(final String text) {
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
                if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
                if ("sent".equals(text)) {
                    waiting = false;
                    status.setText("اتبعت ✓ — مستني الرد");
                    return;
                }
                waiting = false;
                status.setText("قريت الرد ✓");
                if (pendingConvert) {
                    pendingConvert = false;
                    showSaveMenu(text);
                }
            });
        }

        @JavascriptInterface
        public void fail(final String message) {
            ui.post(() -> {
                if (timeoutRun != null) ui.removeCallbacks(timeoutRun);
                waiting = false;
                pendingConvert = false;
                status.setText(message);
                askPasteReply();
            });
        }
    }
}
