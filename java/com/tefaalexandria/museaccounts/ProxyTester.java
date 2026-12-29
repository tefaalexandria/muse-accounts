package com.tefaalexandria.museaccounts;

import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.Authenticator;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import javax.net.ssl.SSLException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Locale;

/** تجربة البروكسي: بيطلب عنوان الـIP من خدمة عامة عن طريق البروكسي ويرجّع النتيجة بالكلام. */
public final class ProxyTester {

    private static final String TAG = "ProxyTester";

    public interface Cb {
        void done(String line);
    }

    private ProxyTester() {
    }

    /** اختبار من غير بروكسي خالص — بيوريك إن نت التليفون نفسه شغال. */
    public static void runDirect(final Cb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                cb.done(testDirect());
            }
        }).start();
    }

    static String testDirect() {
        String firstError = null;
        for (String url : ENDPOINTS) {
            String[] r = attempt(Proxy.NO_PROXY, url, null, null);
            if (r[0] == null) {
                return "النت شغال من غير بروكسي · " + r[1];
            }
            if (firstError == null) {
                firstError = r[0];
            }
        }
        return "النت مش شغال من غير بروكسي: " + (firstError == null ? "مفيش رد" : firstError);
    }

    public static void run(final String hostPort, final String user, final String pass, final Cb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String out = test(hostPort, user, pass);
                cb.done(out);
            }
        }).start();
    }

    static String test(String hostPort, String user, String pass) {
        String host = ProxyManager.host(hostPort);
        int port = ProxyManager.port(hostPort);
        if (host.isEmpty() || port <= 0) {
            return "العنوان غلط — اكتبه بالشكل host:port";
        }
        String firstError = null;
        for (String url : ENDPOINTS) {
            String[] r = attempt(new Proxy(Proxy.Type.HTTP, new InetSocketAddress(host, port)), url, user, pass);
            if (r[0] == null) {
                return r[1];
            }
            if (firstError == null) {
                firstError = r[0];
            }
        }
        return firstError == null ? "البروكسي مش شغال" : firstError;
    }

    private static final String[] ENDPOINTS = {
            "https://ipinfo.io/json",
            "https://api.ipify.org?format=json",
            "https://ifconfig.me/all.json"
    };

    /** بيرجع {null, سطر النتيجة} لو نجح، أو {سبب الفشل, null} لو فشل. */
    private static String[] attempt(Proxy proxy, String urlStr, String user, String pass) {
        long t0 = System.currentTimeMillis();
        HttpURLConnection conn = null;
        try {
            if (user != null && user.length() > 0) {
                final String u = user;
                final String p = pass == null ? "" : pass;
                Authenticator.setDefault(new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        if (getRequestorType() == RequestorType.PROXY) {
                            return new PasswordAuthentication(u, p.toCharArray());
                        }
                        return null;
                    }
                });
            }
            conn = (HttpURLConnection) new URL(urlStr).openConnection(proxy);
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(12000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "MuseAccounts");
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            long ms = System.currentTimeMillis() - t0;
            if (code == 407) {
                return new String[]{"البروكسي رفض اسم المستخدم أو كلمة السر", null};
            }
            if (code != 200) {
                return new String[]{"البروكسي رد بكود " + code, null};
            }
            JSONObject o = new JSONObject(read(conn.getInputStream()));
            String ip = o.optString("ip", "");
            if (ip.isEmpty()) {
                ip = o.optString("ip_addr", "");
            }
            String cc = o.optString("country", "");
            if (ip.isEmpty()) {
                return new String[]{"البروكسي شغال بس الرد مش مفهوم", null};
            }
            String country = countryName(cc);
            String secs = String.format(Locale.US, "%.1f", ms / 1000.0);
            String line = "IP: " + ip + " · " + (country.isEmpty() ? "البلد مش معروف" : country) + " · " + secs + " ثانية";
            return new String[]{null, line};
        } catch (UnknownHostException e) {
            Log.w(TAG, "UnknownHost " + urlStr + " " + e.getMessage(), e);
            return new String[]{"فشل الاسم — مش عارف يوصل لعنوان البروكسي", null};
        } catch (SocketTimeoutException e) {
            Log.w(TAG, "Timeout " + urlStr + " " + e.getMessage(), e);
            return new String[]{"مهلة — مفيش رد من البروكسي. جرّب شبكة تانية، أو بورت 8080/443، أو بروكسي بيسأل على يوزر وباسورد", null};
        } catch (ConnectException e) {
            Log.w(TAG, "Connect " + urlStr + " " + e.getMessage(), e);
            return new String[]{"اتصال مرفوض — مفيش رد من البروكسي", null};
        } catch (SSLException e) {
            Log.w(TAG, "SSL " + urlStr + " " + e.getMessage(), e);
            return new String[]{"الشهادة مرفوضة — البروكسي بيعترض الاتصال", null};
        } catch (java.io.IOException e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            Log.w(TAG, "IO " + urlStr + " " + e.getClass().getName() + ": " + m, e);
            String low = m.toLowerCase();
            if (low.contains("unable to tunnel") || m.contains("407") || low.contains("forbidden")
                    || low.contains("bad gateway") || low.contains("blocked")) {
                return new String[]{"البروكسي رفض الاتصال (" + detail(e) + ")", null};
            }
            if (low.contains("cleartext")) {
                return new String[]{"الاتصال اتقفل — النظام مانع cleartext", null};
            }
            if (low.contains("unexpected end of stream") || low.contains("connection reset")
                    || low.contains("eof")) {
                return new String[]{"البروكسي قطع الاتصال (" + detail(e) + ")", null};
            }
            return new String[]{"مشكلة في الاتصال (" + detail(e) + ")", null};
        } catch (Throwable t) {
            Log.w(TAG, "Throwable " + urlStr + " " + t.getClass().getName() + ": " + t.getMessage(), t);
            return new String[]{"مشكلة في الاختبار (" + detail(t) + ")", null};
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
            Authenticator.setDefault(null);
        }
    }

    static String detail(Throwable t) {
        String n = shortName(t);
        String m = t.getMessage();
        if (m == null) {
            return n;
        }
        m = m.replace('\n', ' ').replace('\r', ' ').trim();
        if (m.isEmpty()) {
            return n;
        }
        if (m.length() > 60) {
            m = m.substring(0, 60);
        }
        return n + ": " + m;
    }

    static String shortName(Throwable t) {
        String n = t.getClass().getSimpleName();
        return n == null || n.isEmpty() ? "خطأ" : n;
    }

    private static String countryName(String cc) {
        if (cc == null || cc.length() != 2) {
            return cc == null ? "" : cc;
        }
        try {
            String name = new Locale.Builder().setRegion(cc.toUpperCase(Locale.US)).build()
                    .getDisplayCountry(new Locale("ar"));
            return name.isEmpty() ? cc.toUpperCase(Locale.US) : name;
        } catch (Throwable t) {
            return cc.toUpperCase(Locale.US);
        }
    }

    private static String read(InputStream in) throws Exception {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) {
            sb.append(line);
        }
        r.close();
        return sb.toString();
    }
}
