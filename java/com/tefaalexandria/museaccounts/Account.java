package com.tefaalexandria.museaccounts;

import org.json.JSONObject;

/** حساب ميوس محفوظ على الجهاز. */
public final class Account {

    public long id;
    public String label = "";
    public String proxyHost = "";
    public String proxyUser = "";
    public String proxyPass = "";
    public String cookies = "";
    public String storage = "";
    public String usage = "";
    public long usageAt = 0L;

    public static Account from(JSONObject o) {
        Account a = new Account();
        a.id = o.optLong("id");
        a.label = o.optString("label", "");
        a.proxyHost = o.optString("proxy", "");
        a.proxyUser = o.optString("proxyUser", "");
        a.proxyPass = Vault.dec(o.optString("proxyPass", ""));
        a.cookies = Vault.dec(o.optString("cookies", ""));
        a.storage = Vault.dec(o.optString("storage", ""));
        a.usage = o.optString("usage", "");
        a.usageAt = o.optLong("usageAt", 0L);
        return a;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("label", label);
            o.put("proxy", proxyHost);
            o.put("proxyUser", proxyUser);
            o.put("proxyPass", Vault.enc(proxyPass));
            o.put("cookies", Vault.enc(cookies));
            o.put("storage", Vault.enc(storage));
            o.put("usage", usage);
            o.put("usageAt", usageAt);
        } catch (Throwable ignored) {
        }
        return o;
    }

    public boolean hasProxy() {
        return proxyHost != null && proxyHost.trim().length() > 0;
    }
}
