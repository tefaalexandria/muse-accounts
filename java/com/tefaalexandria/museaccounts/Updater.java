package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** التحديث من جوه التطبيق: آخر إصدار على جيت هاب، تنزيل، فحص البصمة، وبعدها مثبّت أندرويد. */
public final class Updater {

    public static final String REPO = "tefaalexandria/muse-accounts";
    public static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    public static final String WEB = "https://github.com/" + REPO + "/releases/latest";

    public interface Cb {
        void onResult(Release rel, String error);
    }

    public interface Progress {
        void onText(String s);
    }

    public static final class Release {
        public String version = "";
        public String apkUrl = "";
        public String apkName = "";
        public String sha256 = "";
    }

    private Updater() {
    }

    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    public static void check(final Context c, final Cb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                Release rel = null;
                String err = null;
                try {
                    rel = fetch();
                    if (rel != null && !isNewer(rel.version, versionName(c))) {
                        rel = null;
                    }
                } catch (Throwable t) {
                    err = "مش قادر أسأل جيت هاب دلوقتي";
                }
                cb.onResult(rel, err);
            }
        }).start();
    }

    private static Release fetch() throws Exception {
        String body = get(API, 12000);
        if (body == null) {
            return null;
        }
        JSONObject o = new JSONObject(body);
        String tag = o.optString("tag_name", "");
        if (tag.isEmpty()) {
            return null;
        }
        Release r = new Release();
        r.version = tag.trim().replaceFirst("^[vV]", "");
        JSONArray assets = o.optJSONArray("assets");
        String shaAsset = "";
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.optJSONObject(i);
                if (a == null) {
                    continue;
                }
                String name = a.optString("name", "");
                String url = a.optString("browser_download_url", "");
                String digest = a.optString("digest", "").trim();
                if (name.toLowerCase().endsWith(".apk") && r.apkUrl.isEmpty()) {
                    r.apkName = name;
                    r.apkUrl = url;
                    if (digest.startsWith("sha256:")) {
                        r.sha256 = digest.substring(7).trim();
                    }
                } else if (name.toLowerCase().endsWith(".sha256") && shaAsset.isEmpty()) {
                    shaAsset = url;
                }
            }
        }
        if (r.apkUrl.isEmpty()) {
            return null;
        }
        if (r.sha256.isEmpty() && !shaAsset.isEmpty()) {
            String txt = get(shaAsset, 12000);
            if (txt != null) {
                String t = txt.trim().split("\\s+")[0].trim();
                if (t.matches("(?i)[0-9a-f]{64}")) {
                    r.sha256 = t;
                }
            }
        }
        return r;
    }

    public static void install(final Context c, final Release rel, final Progress p) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (rel.sha256 == null || rel.sha256.isEmpty()) {
                        p.onText("النسخة الجديدة من غير بصمة — مش هثبّتها");
                        return;
                    }
                    p.onText("بنزّل النسخة الجديدة…");
                    File out = new File(c.getCacheDir(), "update.apk");
                    if (!download(rel.apkUrl, out)) {
                        p.onText("التنزيل ما كملش — جرّب تاني");
                        return;
                    }
                    p.onText("بنتأكد من الملف…");
                    String got = sha256(out);
                    if (!got.equalsIgnoreCase(rel.sha256)) {
                        out.delete();
                        p.onText("الملف مش مطابق للبصمة — اتلغى");
                        return;
                    }
                    p.onText("بفتح المثبّت…");
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(Uri.parse("content://com.tefaalexandria.museaccounts.apk/update.apk"),
                            "application/vnd.android.package-archive");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    c.startActivity(i);
                } catch (Throwable t) {
                    p.onText("حصلت مشكلة في التحديث");
                }
            }
        }).start();
    }

    static boolean isNewer(String candidate, String current) {
        String[] a = candidate.split("\\.");
        String[] b = current.split("\\.");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? num(a[i]) : 0;
            int y = i < b.length ? num(b[i]) : 0;
            if (x > y) {
                return true;
            }
            if (x < y) {
                return false;
            }
        }
        return false;
    }

    private static int num(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') {
                sb.append(ch);
            } else {
                break;
            }
        }
        try {
            return sb.length() == 0 ? 0 : Integer.parseInt(sb.toString());
        } catch (Throwable t) {
            return 0;
        }
    }

    private static String get(String url, int timeout) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeout);
            conn.setReadTimeout(timeout);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "MuseAccounts");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            if (conn.getResponseCode() != 200) {
                return null;
            }
            return new String(readAll(conn.getInputStream()), "UTF-8");
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static boolean download(String url, File dest) {
        HttpURLConnection conn = null;
        FileOutputStream fos = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "MuseAccounts");
            conn.setRequestProperty("Accept", "application/octet-stream");
            if (conn.getResponseCode() != 200) {
                return false;
            }
            fos = new FileOutputStream(dest);
            InputStream in = conn.getInputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
            }
            fos.flush();
            in.close();
            return dest.length() > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            try {
                if (fos != null) {
                    fos.close();
                }
            } catch (Throwable ignored) {
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        in.close();
        return bos.toByteArray();
    }

    static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            md.update(buf, 0, n);
        }
        in.close();
        byte[] d = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : d) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
