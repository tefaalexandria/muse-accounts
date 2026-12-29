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
            Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(host, port));
            URL url = new URL("https://ipinfo.io/json");
            conn = (HttpURLConnection) url.openConnection(proxy);
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("User-Agent", "MuseAccounts");
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            long ms = System.currentTimeMillis() - t0;
            if (code == 407) {
                return "البروكسي رفض اسم المستخدم أو كلمة السر";
            }
            if (code != 200) {
                return "البروكسي رد بكود " + code;
            }
            JSONObject o = new JSONObject(read(conn.getInputStream()));
            String ip = o.optString("ip", "");
            String cc = o.optString("country", "");
            if (ip.isEmpty()) {
                return "البروكسي شغال بس الرد مش مفهوم";
            }
            String country = countryName(cc);
            String secs = String.format(Locale.US, "%.1f", ms / 1000.0);
            return "IP: " + ip + " · " + country + " · " + secs + " ثانية";
        } catch (UnknownHostException e) {
            Log.w(TAG, "UnknownHost " + e.getMessage(), e);
            return "فشل الاسم — مش عارف يوصل لعنوان البروكسي";
        } catch (SocketTimeoutException e) {
            Log.w(TAG, "Timeout " + e.getMessage(), e);
            return "مهلة — البروكسي مش بيرد";
        } catch (ConnectException e) {
            Log.w(TAG, "Connect " + e.getMessage(), e);
            return "اتصال مرفوض — مفيش رد من البروكسي";
        } catch (SSLException e) {
            Log.w(TAG, "SSL " + e.getMessage(), e);
            return "الشهادة مرفوضة — البروكسي بيعترض الاتصال";
        } catch (java.io.IOException e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            Log.w(TAG, "IO " + e.getClass().getName() + ": " + m, e);
            String low = m.toLowerCase();
            if (low.contains("unable to tunnel") || m.contains("407") || low.contains("forbidden")) {
                return "البروكسي رفض الاتصال";
            }
            if (low.contains("cleartext")) {
                return "الاتصال اتقفل — النظام مانع cleartext";
            }
            if (low.contains("unexpected end of stream") || low.contains("connection reset")) {
                return "البروكسي قطع الاتصال";
            }
            return "مشكلة في الاتصال (" + shortName(e) + ")";
        } catch (Throwable t) {
            Log.w(TAG, "Throwable " + t.getClass().getName() + ": " + t.getMessage(), t);
            return "مشكلة في الاختبار (" + shortName(t) + ")";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
            Authenticator.setDefault(null);
        }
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
