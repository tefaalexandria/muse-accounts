package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebView;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * جلسة كل حساب لوحدها: بنحفظ كوكيز الحساب ومحتوى التخزين المحلي بتاعه،
 * وبنرجّعهم قبل ما نفتح الصفحة، فالحسابات ما بتخرجش بعضها.
 */
public final class Session {

    private static final String PREF = "muse_accounts";
    private static final String KEY_ACTIVE = "active_id";

    public static final String DUMP_JS =
            "(function(){try{var o={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);o[k]=localStorage.getItem(k);}"
            + "var s={};for(var j=0;j<sessionStorage.length;j++){var k2=sessionStorage.key(j);s[k2]=sessionStorage.getItem(k2);}"
            + "return JSON.stringify({ls:o,ss:s});}catch(e){return '';}})()";

    private Session() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String unquote(String v) {
        if (v == null) {
            return "";
        }
        if (v.length() > 1 && v.charAt(0) == '"') {
            try {
                Object o = new JSONTokener(v).nextValue();
                return o instanceof String ? (String) o : v;
            } catch (Throwable t) {
                return v;
            }
        }
        return v;
    }

    public static void activate(final Context c, final Account a, final Runnable then) {
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.removeAllCookies(null);
        cm.flush();
        try {
            JSONObject jar = new JSONObject(a.cookies == null || a.cookies.isEmpty() ? "{}" : a.cookies);
            Iterator<String> it = jar.keys();
            while (it.hasNext()) {
                String origin = it.next();
                String cookie = jar.optString(origin, "");
                if (cookie != null && cookie.length() > 0) {
                    cm.setCookie(origin, cookie);
                }
            }
        } catch (Throwable ignored) {
        }
        cm.flush();
        prefs(c).edit().putLong(KEY_ACTIVE, a.id).apply();
        ProxyManager.applyOrClear(c, a, then);
    }

    public static void clearProxy(Context c, Runnable then) {
        ProxyManager.applyOrClear(c, new Account(), then);
    }

    public static void saveCookies(Context c, Account a, Set<String> origins) {
        if (a == null) {
            return;
        }
        CookieManager cm = CookieManager.getInstance();
        cm.flush();
        Set<String> all = new LinkedHashSet<>();
        all.add("https://muse.ai");
        all.add("https://www.muse.ai");
        try {
            JSONObject old = new JSONObject(a.cookies == null || a.cookies.isEmpty() ? "{}" : a.cookies);
            Iterator<String> it = old.keys();
            while (it.hasNext()) {
                all.add(it.next());
            }
        } catch (Throwable ignored) {
        }
        if (origins != null) {
            all.addAll(origins);
        }
        JSONObject jar = new JSONObject();
        for (String o : all) {
            String v = cm.getCookie(o);
            if (v != null && v.length() > 0) {
                try {
                    jar.put(o, v);
                } catch (Throwable ignored) {
                }
            }
        }
        a.cookies = jar.toString();
        Store.get(c).save(a);
    }

    public static void captureStorage(final Context c, final Account a, WebView w) {
        if (a == null || w == null) {
            return;
        }
        w.evaluateJavascript(DUMP_JS, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                String json = unquote(v);
                if (json != null && json.startsWith("{")) {
                    a.storage = json;
                    Store.get(c).save(a);
                }
            }
        });
    }

    public static boolean hasStorage(Account a) {
        if (a == null || a.storage == null || a.storage.isEmpty()) {
            return false;
        }
        try {
            JSONObject o = new JSONObject(a.storage);
            JSONObject ls = o.optJSONObject("ls");
            JSONObject ss = o.optJSONObject("ss");
            return (ls != null && ls.length() > 0) || (ss != null && ss.length() > 0);
        } catch (Throwable t) {
            return false;
        }
    }

    public static String restoreJs(Account a) {
        String ls = "{}";
        String ss = "{}";
        try {
            JSONObject o = new JSONObject(a.storage);
            JSONObject l = o.optJSONObject("ls");
            JSONObject s = o.optJSONObject("ss");
            if (l != null) {
                ls = l.toString();
            }
            if (s != null) {
                ss = s.toString();
            }
        } catch (Throwable ignored) {
        }
        return "(function(){try{localStorage.clear();sessionStorage.clear();var ls=" + ls + ";"
                + "for(var k in ls){localStorage.setItem(k,ls[k]);}var ss=" + ss + ";"
                + "for(var k in ss){sessionStorage.setItem(k,ss[k]);}return 'ok';}catch(e){return 'err';}})()";
    }
}
