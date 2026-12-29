package com.tefaalexandria.museaccounts;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** حاجات الشكل المشتركة بين الشاشات. */
public final class Ui {

    public static final int NAVY = Color.parseColor("#17324D");
    public static final int GOLD = Color.parseColor("#C9A227");
    public static final int BG = Color.parseColor("#F5F6F8");
    public static final int TEXT = Color.parseColor("#12212E");
    public static final int MUTED = Color.parseColor("#66788A");
    public static final int GREEN = Color.parseColor("#1E7D4F");
    public static final int RED = Color.parseColor("#B3261E");
    public static final int LINE = Color.parseColor("#E2E6EB");

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(c.getResources().getDisplayMetrics().density * v);
    }

    public static GradientDrawable fill(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable outline(int fillColor, int strokeColor, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, 1f), strokeColor);
        return d;
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
}
