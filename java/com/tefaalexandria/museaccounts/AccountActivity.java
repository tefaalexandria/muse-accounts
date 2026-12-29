package com.tefaalexandria.museaccounts;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.HttpAuthHandler;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashSet;
import java.util.Set;

/** شاشة حساب واحد: متصفح جوه التطبيق بجلسة الحساب، وتحته/فوقه نسبة الاستخدام. */
public class AccountActivity extends Activity {

    public static final String EXTRA_ID = "account_id";
    private static final String HOME = "https://muse.ai/";
    private static final String BOOT = "https://muse.ai/robots.txt";

    private WebView web;
    private Account account;
    private TextView usageLine;
    private TextView title;
    private TextView proxyChip;
    private boolean bootstrapping;
    private final Set<String> origins = new LinkedHashSet<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        account = Store.get(this).byId(getIntent().getLongExtra(EXTRA_ID, 0L));
        if (account == null) {
            finish();
            return;
        }
        setContentView(build());
        bind();
        Session.activate(this, account, new Runnable() {
            @Override
            public void run() {
                open();
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        final Account next = Store.get(this).byId(intent.getLongExtra(EXTRA_ID, 0L));
        if (next == null || next.id == account.id) {
            return;
        }
        final Account prev = account;
        final boolean[] done = {false};
        final Runnable swap = new Runnable() {
            @Override
            public void run() {
                if (done[0]) {
                    return;
                }
                done[0] = true;
                Session.saveCookies(AccountActivity.this, prev, origins);
                account = next;
                origins.clear();
                bind();
                Session.activate(AccountActivity.this, next, new Runnable() {
                    @Override
                    public void run() {
                        open();
                    }
                });
            }
        };
        if (web != null) {
            web.evaluateJavascript(Session.DUMP_JS, new ValueCallback<String>() {
                @Override
                public void onReceiveValue(String v) {
                    String json = Session.unquote(v);
                    if (json != null && json.startsWith("{")) {
                        prev.storage = json;
                        Store.get(AccountActivity.this).save(prev);
                    }
                    swap.run();
                }
            });
            web.postDelayed(swap, 900);
        } else {
            swap.run();
        }
    }

    private View build() {
        LinearLayout root = Ui.column(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = Ui.column(this);
        header.setBackgroundColor(Ui.NAVY);
        header.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 8));

        LinearLayout row = Ui.row(this);
        TextView back = Ui.text(this, "‹", 26, 0xFFFFFFFF, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(back);

        title = Ui.text(this, account.label, 17, 0xFFFFFFFF, true);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        proxyChip = Ui.text(this, "بروكسي", 10, Ui.NAVY, true);
        proxyChip.setGravity(Gravity.CENTER);
        proxyChip.setBackground(Ui.fill(Ui.GOLD, 8, this));
        proxyChip.setPadding(Ui.dp(this, 6), Ui.dp(this, 1), Ui.dp(this, 6), Ui.dp(this, 1));
        proxyChip.setVisibility(View.GONE);
        row.addView(proxyChip);

        TextView refresh = Ui.text(this, "⟳", 20, 0xFFFFFFFF, true);
        refresh.setGravity(Gravity.CENTER);
        refresh.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (web != null) {
                    web.reload();
                }
            }
        });
        row.addView(refresh);
        header.addView(row);

        usageLine = Ui.text(this, "", 13, 0xFFDCE6F0, false);
        usageLine.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 6), 0);
        usageLine.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showRaw();
                return true;
            }
        });
        header.addView(usageLine);
        root.addView(header);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setGeolocationEnabled(false);
        s.setSaveFormData(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String u) {
                return !allowed(Uri.parse(u));
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                return !allowed(r.getUrl());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (bootstrapping) {
                    bootstrapping = false;
                    v.evaluateJavascript(Session.restoreJs(account), new ValueCallback<String>() {
                        @Override
                        public void onReceiveValue(String s) {
                            web.loadUrl(HOME);
                        }
                    });
                    return;
                }
                track(url);
                Session.saveCookies(AccountActivity.this, account, origins);
                Session.captureStorage(AccountActivity.this, account, v);
                readUsage();
            }

            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                h.cancel();
            }

            @Override
            public void onReceivedHttpAuthRequest(WebView v, HttpAuthHandler h, String host, String realm) {
                if (account.hasProxy() && host != null
                        && host.equalsIgnoreCase(ProxyManager.host(account.proxyHost))
                        && account.proxyUser != null && !account.proxyUser.isEmpty()) {
                    h.proceed(account.proxyUser, account.proxyPass);
                } else {
                    h.cancel();
                }
            }
        });
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        web.setLayoutParams(wlp);
        root.addView(web);

        return root;
    }

    private boolean allowed(Uri u) {
        String sc = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
        return "https".equals(sc);
    }

    private void bind() {
        if (title != null) {
            title.setText(account.label);
        }
        if (proxyChip != null) {
            proxyChip.setVisibility(account.hasProxy() ? View.VISIBLE : View.GONE);
        }
        showUsage(savedResult());
    }

    private UsageReader.Result savedResult() {
        if (account.usage == null || account.usage.isEmpty()) {
            return null;
        }
        return UsageReader.parse(account.usage);
    }

    private void open() {
        bootstrapping = false;
        if (Session.hasStorage(account)) {
            bootstrapping = true;
            web.loadUrl(BOOT);
        } else {
            web.loadUrl(HOME);
        }
    }

    private void track(String url) {
        try {
            Uri u = Uri.parse(url);
            String host = u.getHost();
            if (host != null && host.length() > 0) {
                origins.add(u.getScheme() + "://" + host);
            }
        } catch (Throwable ignored) {
        }
    }

    private void readUsage() {
        web.evaluateJavascript(UsageReader.JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                String json = Session.unquote(v);
                UsageReader.Result r = UsageReader.parse(json);
                account.usage = r.raw;
                if (r.found()) {
                    account.usageAt = System.currentTimeMillis();
                }
                Store.get(AccountActivity.this).save(account);
                showUsage(r);
            }
        });
    }

    private void showUsage(UsageReader.Result r) {
        if (usageLine == null) {
            return;
        }
        boolean ok = r != null && r.found();
        String line = r == null ? "الأسبوعي: غير متاح" : r.summary();
        if (ok && r.remainingPct != null) {
            line = line + "   ·   فاضل " + r.remainingPct + "%";
        }
        usageLine.setText(line);
        usageLine.setTextColor(ok ? 0xFFFFFFFF : 0xFFB9C6D4);
    }

    private void showRaw() {
        StringBuilder sb = new StringBuilder();
        sb.append("الإصدار ").append(Updater.versionName(this)).append("\n\n");
        if (account.usage == null || account.usage.isEmpty()) {
            sb.append("مفيش قراءة محفوظة.");
        } else {
            try {
                org.json.JSONArray items = new org.json.JSONObject(account.usage).optJSONArray("items");
                int shown = 0;
                for (int i = 0; items != null && i < items.length() && shown < 25; i++) {
                    org.json.JSONObject it = items.optJSONObject(i);
                    if (it == null) {
                        continue;
                    }
                    String t = it.optString("t", "");
                    if (!t.matches(".*\\d.*")) {
                        continue;
                    }
                    sb.append("• ").append(t).append("\n   ← ").append(it.optString("l", "")).append("\n");
                    shown++;
                }
                if (shown == 0) {
                    sb.append("الصفحة مفيهاش أرقام مفهومة.");
                }
            } catch (Throwable t) {
                sb.append("القراءة المحفوظة مش مفهومة.");
            }
        }
        new android.app.AlertDialog.Builder(this).setTitle("اللي اتقرا من الصفحة")
                .setMessage(sb.toString()).setPositiveButton("تمام", null).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null && account != null) {
            Session.saveCookies(this, account, origins);
            Session.captureStorage(this, account, web);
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

    @Override
    protected void onDestroy() {
        Session.clearProxy(this, new Runnable() {
            @Override
            public void run() {
            }
        });
        if (web != null) {
            web.stopLoading();
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
