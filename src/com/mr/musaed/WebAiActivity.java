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
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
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
    private FrameLayout webWrap;
    private LinearLayout errorBox;
    private TextView errorText;
    private TextView errorUrl;
    private boolean pageLoaded = false;
    private boolean renderGone = false;
    private Runnable watchdog;
    private LinearLayout googleHint;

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

    /** مضيفات أساسية ما ينفعش نقطعها أبدًا (بتكسر المواقع). */
    private static final String[] ALLOW = {
            "google.com", "googleapis.com", "gstatic.com", "googleusercontent.com", "withgoogle.com",
            "openai.com", "oaistatic.com", "oaiusercontent.com", "chatgpt.com",
            "anthropic.com", "claude.ai", "perplexity.ai", "x.ai", "grok.com",
            "mistral.ai", "huggingface.co", "hf.co", "qwen.ai", "alibabacloud.com",
            "meta.ai", "deepseek.com", "jsdelivr.net", "cloudflare.com", "github.com",
            "githubusercontent.com", "microsoft.com", "copilot.microsoft.com", "bing.com",
            "duckduckgo.com", "live.com", "msn.com"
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
            CookieManager.getInstance().flush();
        } catch (Exception ignored) {
        }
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

        TextView chromeBtn = tv("كروم ↗", 11.5f, Ui.color("#2D6CDF"), true);
        chromeBtn.setGravity(Gravity.CENTER);
        chromeBtn.setBackground(Ui.round(0xFFE7EEFC, 12f, this));
        chromeBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        chromeBtn.setOnClickListener(v -> openInChrome());
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chlp.setMarginEnd(Ui.dp(this, 8));
        chromeBtn.setLayoutParams(chlp);
        top.addView(chromeBtn);

        if (site != null && Sites.SEC_VIDEO.equals(site.section)) {
            TextView promptChip = tv("وصف عربي", 11.5f, Ui.color("#2D6CDF"), true);
            promptChip.setGravity(Gravity.CENTER);
            promptChip.setBackground(Ui.round(0xFFFFF7E6, 12f, this));
            promptChip.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pclp.setMarginEnd(Ui.dp(this, 8));
            promptChip.setLayoutParams(pclp);
            promptChip.setOnClickListener(v -> startActivity(new Intent(this, PromptActivity.class)));
            top.addView(promptChip);
        }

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

        // ---- تنبيه جوجل: تسجيل الدخول مرفوض جوه التطبيق ----
        googleHint = new LinearLayout(this);
        googleHint.setOrientation(LinearLayout.HORIZONTAL);
        googleHint.setGravity(Gravity.CENTER_VERTICAL);
        googleHint.setBackgroundColor(Ui.color("#FFF7E6"));
        googleHint.setPadding(ph, Ui.dp(this, 7), ph, Ui.dp(this, 7));
        googleHint.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView gh = tv("جوجل بترفض تسجيل الدخول جوه التطبيق — افتحه في كروم.", 11f,
                Ui.color("#8A5A00"), false);
        gh.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        googleHint.addView(gh);
        TextView ghBtn = tv("افتح في كروم", 11f, Ui.color("#2D6CDF"), true);
        ghBtn.setBackground(Ui.round(0xFFFFFFFF, 10f, this));
        ghBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        ghBtn.setOnClickListener(v -> openInChrome());
        googleHint.addView(ghBtn);
        googleHint.setVisibility(View.GONE);
        root.addView(googleHint);

        // ---- الويب ----
        webWrap = new FrameLayout(this);
        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setLoadsImagesAutomatically(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setSupportMultipleWindows(false);
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(false);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        ws.setMediaPlaybackRequiresUserGesture(true);
        ws.setUserAgentString(chromeUa());
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(), "MusaedBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view,
                                                                            WebResourceRequest req) {
                if (!prefs.webAds() || req == null) return null;
                try {
                    if (req.isForMainFrame()) return null;
                    String host = req.getUrl().getHost();
                    if (host == null) return null;
                    String h = host.toLowerCase();
                    if (allowedHost(h) || sameSite(h)) return null;
                    for (String b : BLOCKED) {
                        if (h.equals(b) || h.endsWith("." + b)) {
                            return new android.webkit.WebResourceResponse("text/plain", "utf-8",
                                    new java.io.ByteArrayInputStream(new byte[0]));
                        }
                    }
                } catch (Exception ignored) {
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                pageLoaded = false;
                hideError();
                status.setText("بيفتح…");
                updateGoogleHint(url);
                startWatchdog();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pageLoaded = true;
                ui.removeCallbacks(watchdog);
                hideError();
                status.setText("جاهز — اتكلم أو اكتب في الموقع");
                updateGoogleHint(url);
                try {
                    CookieManager.getInstance().flush();
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                super.onReceivedError(view, req, err);
                if (req == null || !req.isForMainFrame()) return;
                String desc = "";
                try {
                    desc = err == null ? "" : String.valueOf(err.getDescription());
                } catch (Exception ignored) {
                }
                showError("الموقع مفتحش" + (desc.isEmpty() ? "" : " — " + desc), req.getUrl().toString());
            }

            @Override
            @SuppressWarnings("deprecation")
            public void onReceivedError(WebView view, int code, String description, String failingUrl) {
                super.onReceivedError(view, code, description, failingUrl);
                if (Build.VERSION.SDK_INT >= 23) return;
                if (failingUrl != null && view.getUrl() != null && failingUrl.equals(view.getUrl())) {
                    showError("الموقع مفتحش" + (description == null ? "" : " — " + description), failingUrl);
                }
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest req,
                                            android.webkit.WebResourceResponse res) {
                super.onReceivedHttpError(view, req, res);
                if (req == null || !req.isForMainFrame() || res == null) return;
                int code = res.getStatusCode();
                if (code >= 400) {
                    showError("الموقع رد بكود " + code + " — غالبًا رافض المتصفح الداخلي.", req.getUrl().toString());
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                renderGone = true;
                pageLoaded = false;
                showError("الصفحة وقعت (نفدت ذاكرة المتصفح الداخلي). جرّب تحاول تاني.", site.url);
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        applyDesktop();
        webWrap.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        errorBox = buildErrorBox();
        webWrap.addView(errorBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        errorBox.setVisibility(View.GONE);
        root.addView(webWrap, new LinearLayout.LayoutParams(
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
        m.getMenu().add(0, 5, 4, "افتح في كروم");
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
                case 5:
                    openInChrome();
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

    /** إصدار كروم اللي جوه WebView الجهاز. */
    private String engineVersion() {
        try {
            String def = WebSettings.getDefaultUserAgent(this);
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("Chrome/([0-9]+(?:\\.[0-9]+)*)").matcher(def);
            if (m.find()) return m.group(1);
        } catch (Exception ignored) {
        }
        return "120.0.0.0";
    }

    /** UA كروم موبايل حديث: نشيل علامة WebView (wv) وVersion/ اللي المواقع بترفضها. */
    private String chromeUa() {
        String def;
        try {
            def = WebSettings.getDefaultUserAgent(this);
        } catch (Exception e) {
            return "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/120.0.0.0 Mobile Safari/537.36";
        }
        String ua = def.replace("; wv", "").replace(" wv", "")
                .replaceAll("Version/[0-9.]+\\s*", "");
        if (!ua.contains("Mobile")) ua = ua + " Mobile";
        return ua;
    }

    private boolean allowedHost(String h) {
        for (String a : ALLOW) if (h.equals(a) || h.endsWith("." + a)) return true;
        return false;
    }

    /** نفس موقع الصفحة أو نفس الدومين الأساسي. */
    private boolean sameSite(String h) {
        try {
            String page = site == null ? "" : site.url;
            String ph = Uri.parse(page).getHost();
            if (ph == null) return false;
            ph = ph.toLowerCase();
            if (ph.startsWith("www.")) ph = ph.substring(4);
            if (h.equals(ph) || h.endsWith("." + ph)) return true;
            String base = baseDomain(ph);
            return !base.isEmpty() && (h.equals(base) || h.endsWith("." + base));
        } catch (Exception e) {
            return false;
        }
    }

    private String baseDomain(String host) {
        String[] parts = host.split("\\.");
        if (parts.length < 2) return host;
        return parts[parts.length - 2] + "." + parts[parts.length - 1];
    }

    private void startWatchdog() {
        ui.removeCallbacks(watchdog);
        watchdog = () -> {
            if (!pageLoaded && errorBox != null && errorBox.getVisibility() != View.VISIBLE) {
                showError("الموقع مفتحش في ٢٥ ثانية — ممكن يكون بطيء أو رافض المتصفح الداخلي.",
                        web == null ? site.url : web.getUrl());
            }
        };
        ui.postDelayed(watchdog, 25000);
    }

    private LinearLayout buildErrorBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Ui.color("#F4F6FB"));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 24);
        box.setPadding(pad, pad, pad, pad);

        TextView t = tv("الصفحة مش راضية تفتح", 17f, Ui.color("#101828"), true);
        t.setGravity(Gravity.CENTER);
        box.addView(t);

        errorText = tv("", 12.5f, Ui.color("#667085"), false);
        errorText.setGravity(Gravity.CENTER);
        errorText.setPadding(0, Ui.dp(this, 10), 0, 0);
        box.addView(errorText);

        errorUrl = tv("", 10.5f, Ui.color("#98A2B3"), false);
        errorUrl.setGravity(Gravity.CENTER);
        errorUrl.setPadding(0, Ui.dp(this, 6), 0, 0);
        box.addView(errorUrl);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 18);
        row.setLayoutParams(rlp);

        TextView retry = tv("حاول تاني", 13.5f, 0xFFFFFFFF, true);
        retry.setGravity(Gravity.CENTER);
        retry.setBackground(Ui.round(0xFF2D6CDF, 16f, this));
        retry.setPadding(Ui.dp(this, 18), Ui.dp(this, 11), Ui.dp(this, 18), Ui.dp(this, 11));
        retry.setOnClickListener(v -> retryLoad());
        row.addView(retry);

        TextView chrome = tv("افتح في كروم", 13.5f, Ui.color("#2D6CDF"), true);
        chrome.setGravity(Gravity.CENTER);
        chrome.setBackground(Ui.round(0xFFE7EEFC, 16f, this));
        chrome.setPadding(Ui.dp(this, 18), Ui.dp(this, 11), Ui.dp(this, 18), Ui.dp(this, 11));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMarginStart(Ui.dp(this, 8));
        chrome.setLayoutParams(clp);
        chrome.setOnClickListener(v -> openInChrome());
        row.addView(chrome);
        box.addView(row);

        TextView hint = tv("لو الموقع بيفتح في كروم ومش هنا، المشكلة في المتصفح الداخلي (WebView) "
                + "اللي على الجهاز — تحديثه من جوجل بلاي بيحل معظم الحالات.", 11f,
                Ui.color("#98A2B3"), false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 16), 0, 0);
        box.addView(hint);
        return box;
    }

    private void showError(String message, String url) {
        pageLoaded = false;
        if (errorBox == null) return;
        errorText.setText(message);
        errorUrl.setText(url == null ? "" : url);
        errorBox.setVisibility(View.VISIBLE);
        status.setText("مشكلة في التحميل");
        ui.removeCallbacks(watchdog);
    }

    private void hideError() {
        if (errorBox != null) errorBox.setVisibility(View.GONE);
    }

    private void retryLoad() {
        hideError();
        if (renderGone || web == null) {
            recreate();
            return;
        }
        pageLoaded = false;
        status.setText("بيحاول تاني…");
        startWatchdog();
        try {
            web.reload();
        } catch (Exception e) {
            recreate();
        }
    }

    /** مواقع جوجل: تسجيل الدخول جوه WebView مرفوض — نعرض تنبيه بزرار كروم. */
    private void updateGoogleHint(String url) {
        if (googleHint == null) return;
        boolean google = false;
        try {
            String h = Uri.parse(url == null ? "" : url).getHost();
            if (h != null) {
                String host = h.toLowerCase();
                google = host.equals("google.com") || host.endsWith(".google.com")
                        || host.endsWith("accounts.google.com") || host.endsWith("googleusercontent.com");
            }
        } catch (Exception ignored) {
        }
        googleHint.setVisibility(google ? View.VISIBLE : View.GONE);
    }

    private void openInChrome() {
        String url = web != null && web.getUrl() != null ? web.getUrl() : site.url;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.setPackage("com.android.chrome");
        try {
            startActivity(i);
            return;
        } catch (Exception ignored) {
        }
        i.setPackage(null);
        try {
            startActivity(i);
        } catch (Exception e) {
            Ui.toast(this, "مفيش متصفح على الجهاز");
        }
    }

    private void applyDesktop() {
        if (web == null) return;
        WebSettings ws = web.getSettings();
        if (prefs.webDesktop()) {
            ws.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/" + engineVersion() + " Safari/537.36");
            ws.setUseWideViewPort(true);
            ws.setLoadWithOverviewMode(true);
            ws.setSupportZoom(true);
            ws.setBuiltInZoomControls(true);
            ws.setDisplayZoomControls(false);
        } else {
            ws.setUserAgentString(chromeUa());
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
