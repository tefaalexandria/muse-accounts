package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewFeature;

import java.util.concurrent.Executor;

/** بيوجّه الـWebView على بروكسي الحساب، أو بيرجّعه عادي لو مفيش بروكسي. */
public final class ProxyManager {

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

    public static void applyOrClear(Context c, Account a, final Runnable then) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            then.run();
            return;
        }
        final Executor ex = new Executor() {
            @Override
            public void execute(Runnable r) {
                new Handler(Looper.getMainLooper()).post(r);
            }
        };
        try {
            ProxyController pc = ProxyController.getInstance();
            String h = host(a.proxyHost);
            int p = port(a.proxyHost);
            if (a.hasProxy() && !h.isEmpty() && p > 0) {
                ProxyConfig cfg = new ProxyConfig.Builder()
                        .addProxyRule(h + ":" + p)
                        .addBypassRule("<local>")
                        .build();
                pc.setProxyOverride(cfg, ex, new Runnable() {
                    @Override
                    public void run() {
                        then.run();
                    }
                });
            } else {
                pc.clearProxyOverride(ex, new Runnable() {
                    @Override
                    public void run() {
                        then.run();
                    }
                });
            }
        } catch (Throwable t) {
            then.run();
        }
    }
}
