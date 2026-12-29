package com.tefaalexandria.museaccounts;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * بيقرا نسبة الاستخدام الأسبوعي من صفحة ميوس.
 * بياخد النسبة اللي جنبها كلام عن الأسبوع بس، ومش بيخمّن رقم لو ملقاش.
 */
public final class UsageReader {

    /** بيلف على النصوص الظاهرة في الصفحة ويرجّع كل رقم مع الكلام اللي حواليه. */
    public static final String JS =
            "(function(){try{var out=[];var seen={};var all=document.querySelectorAll('body *');"
            + "function vis(el){var r=el.getBoundingClientRect();if(r.width<1||r.height<1)return false;"
            + "var s=getComputedStyle(el);if(s.visibility==='hidden'||s.display==='none')return false;"
            + "var o=parseFloat(s.opacity);return !(o>=0&&o<0.05);}"
            + "for(var i=0;i<all.length&&out.length<200;i++){var el=all[i];if(el.children.length)continue;"
            + "var t=(el.textContent||'').replace(/\\s+/g,' ').trim();if(!t||t.length>120)continue;"
            + "if(!/[0-9]/.test(t))continue;if(!vis(el))continue;"
            + "var label=t;var p=el.parentElement;for(var d=0;d<3&&p;d++){"
            + "var pt=(p.textContent||'').replace(/\\s+/g,' ').trim();if(pt.length<=220)label=pt;p=p.parentElement;}"
            + "var k=t+'|'+label;if(seen[k])continue;seen[k]=1;out.push({t:t,l:label});}"
            + "return JSON.stringify({url:location.href,title:document.title,items:out});"
            + "}catch(e){return JSON.stringify({error:String(e),items:[]});}})()";

    private static final Pattern PCT = Pattern.compile("(\\d{1,3}(?:[.,]\\d+)?)\\s*%");
    private static final Pattern OF = Pattern.compile("(\\d{1,6})\\s*(?:of|/|من)\\s*(\\d{1,6})");

    private static final String[] WEEK = {"week", "weekly", "this week", "أسبوع", "اسبوع", "الأسبوع", "الاسبوع"};
    private static final String[] REMAIN = {"remain", "remaining", "left", "فاضل", "متبق", "متبقي", "متبقى", "باقي"};
    private static final String[] USED = {"usage", "used", "استخدام", "استخدم", "مستخدم"};

    public static final class Result {
        public String usedPct;
        public String remainingPct;
        public String ofUsed;
        public String ofTotal;
        public String label;
        public String raw = "";

        public boolean found() {
            return usedPct != null || remainingPct != null || ofUsed != null;
        }

        public String summary() {
            if (ofUsed != null) {
                return "الأسبوعي: " + ofUsed + " من " + ofTotal;
            }
            if (usedPct != null) {
                return "الأسبوعي: " + usedPct + "%";
            }
            return "غير متاح";
        }
    }

    private UsageReader() {
    }

    public static Result parse(String json) {
        Result r = new Result();
        r.raw = json == null ? "" : json;
        if (json == null) {
            return r;
        }
        JSONArray items;
        try {
            items = new JSONObject(json).optJSONArray("items");
        } catch (Throwable t) {
            return r;
        }
        if (items == null) {
            return r;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null) {
                continue;
            }
            String t = it.optString("t", "");
            String l = it.optString("l", "");
            String both = (l + " " + t).toLowerCase();
            if (!hasAny(both, WEEK)) {
                continue;
            }
            Matcher of = OF.matcher(t);
            if (r.ofUsed == null && of.find()) {
                r.ofUsed = of.group(1);
                r.ofTotal = of.group(2);
                r.label = t;
            }
            Matcher m = PCT.matcher(t);
            if (!m.find()) {
                m = PCT.matcher(l);
                if (!m.find()) {
                    continue;
                }
            }
            String val = m.group(1).replace(',', '.');
            if (hasAny(both, REMAIN)) {
                if (r.remainingPct == null) {
                    r.remainingPct = val;
                    if (r.label == null) {
                        r.label = t;
                    }
                }
            } else if (hasAny(both, USED) || r.usedPct == null) {
                if (r.usedPct == null) {
                    r.usedPct = val;
                    if (r.label == null) {
                        r.label = t;
                    }
                }
            }
            if (r.usedPct != null && r.remainingPct != null && r.ofUsed != null) {
                break;
            }
        }
        return r;
    }

    private static boolean hasAny(String s, String[] keys) {
        for (String k : keys) {
            if (s.contains(k)) {
                return true;
            }
        }
        return false;
    }
}
