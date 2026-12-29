package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * بيوجّه الـWebView على بروكسي الحساب.
 * ملاحظة مهمة: ProxyController بيسري على العملية كلها، والتطبيق بيستخدم WebView واحد بس
 * في نفس الوقت (شاشة الحساب)، فالتوجيه بيتظبط قبل كل فتح حساب وبيتمسح لو الحساب مالوش بروكسي.
 * عشان كده مفيش مسح عند الخروج: الترتيب المضمون إن آخر طلب هو اللي بيسري.
 */
public final class ProxyManager {

    public interface Cb {
        void done(String error);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicInteger LATEST = new AtomicInteger(0);
    private static final Executor MAIN_EXEC = new Executor() {
        @Override
        public void execute(Runnable r) {
            MAIN.post(r);
        }
    };

    private ProxyManager() {
    }

    public static String host(String hostPort) {
        String s = strip(hostPort);
        int colon = s.lastIndexOf(':');
        if (colon > 0) {
            s = s.substring(0, colon);
        }
        return s.trim();
    }

    public static int port(String hostPort) {
        String s = strip(hostPort);
        int colon = s.lastIndexOf(':');
        if (colon <= 0) {
            return -1;
        }
        try {
            int p = Integer.parseInt(s.substring(colon + 1).trim());
            return (p > 0 && p < 65536) ? p : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** "host:port" أو "http://host:port" أو "socks5://host:port" -> نص فيه السكيم صريح. */
    public static String ruleUrl(String hostPort) {
        String s = hostPort == null ? "" : hostPort.trim();
        String scheme = "http";
        int idx = s.indexOf("://");
        if (idx > 0) {
            String sc = s.substring(0, idx).toLowerCase();
            if (sc.equals("socks") || sc.equals("socks5")) {
                scheme = "socks5";
            } else if (sc.equals("https")) {
                scheme = "https";
            } else {
                scheme = "http";
            }
            s = s.substring(idx + 3);
        }
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        return scheme + "://" + s.trim();
    }

    private static String strip(String hostPort) {
        if (hostPort == null) {
            return "";
        }
        String s = hostPort.trim();
        int i = s.indexOf("://");
        if (i >= 0) {
            s = s.substring(i + 3);
        }
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        return s;
    }

    public static void apply(final Context c, final Account a, final Cb cb) {
        final int gen = LATEST.incrementAndGet();
        final boolean wanted = a != null && a.hasProxy();
        final String h = wanted ? host(a.proxyHost) : "";
        final int p = wanted ? port(a.proxyHost) : -1;

        if (wanted && (h.isEmpty() || p <= 0)) {
            cb.done("عنوان البروكسي ناقص — اكتبه host:port");
            return;
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            cb.done(wanted ? "البروكسي مش مدعوم على الجهاز ده" : null);
            return;
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    ProxyController pc = ProxyController.getInstance();
                    Runnable done = new Runnable() {
                        @Override
                        public void run() {
                            if (gen == LATEST.get()) {
                                cb.done(null);
                            }
                        }
                    };
                    if (wanted) {
                        ProxyConfig cfg = new ProxyConfig.Builder()
                                .addProxyRule(ruleUrl(a.proxyHost))
                                .addBypassRule("<local>")
                                .build();
                        pc.setProxyOverride(cfg, MAIN_EXEC, done);
                    } else {
                        pc.clearProxyOverride(MAIN_EXEC, done);
                    }
                } catch (Throwable t) {
                    if (gen == LATEST.get()) {
                        cb.done(wanted ? "البروكسي مش اتطبّق" : null);
                    }
                }
            }
        });
    }
}
