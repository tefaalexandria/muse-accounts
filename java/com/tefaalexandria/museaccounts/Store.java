package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** تخزين الحسابات محليًا. */
public final class Store {

    private static final String PREF = "muse_accounts";
    private static final String KEY = "data";

    private static Store instance;

    private final SharedPreferences sp;
    private final JSONArray arr;

    public static synchronized Store get(Context c) {
        if (instance == null) {
            instance = new Store(c.getApplicationContext());
        }
        return instance;
    }

    private Store(Context c) {
        sp = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        JSONArray a;
        try {
            a = new JSONArray(sp.getString(KEY, "[]"));
        } catch (Throwable t) {
            a = new JSONArray();
        }
        arr = a;
    }

    public synchronized List<Account> all() {
        List<Account> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                out.add(Account.from(o));
            }
        }
        return out;
    }

    public synchronized Account byId(long id) {
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("id") == id) {
                return Account.from(o);
            }
        }
        return null;
    }

    public synchronized Account add(String label) {
        Account a = new Account();
        a.id = System.currentTimeMillis();
        a.label = label;
        arr.put(a.toJson());
        persist();
        return a;
    }

    public synchronized void save(Account a) {
        if (a == null) {
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("id") == a.id) {
                try {
                    arr.put(i, a.toJson());
                } catch (Throwable ignored) {
                }
                persist();
                return;
            }
        }
        arr.put(a.toJson());
        persist();
    }

    public synchronized void remove(long id) {
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optLong("id") == id) {
                arr.remove(i);
                persist();
                return;
            }
        }
    }

    private void persist() {
        sp.edit().putString(KEY, arr.toString()).apply();
    }
}
