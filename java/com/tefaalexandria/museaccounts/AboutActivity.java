package com.tefaalexandria.museaccounts;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** «عن التطبيق» بنفس شكل باقي تطبيقاته. */
public class AboutActivity extends Activity {

    private static final String EMAIL = "ebnalex@gmail.com";
    private static final String PHONE = "01270180195";

    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.column(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout header = Ui.row(this);
        header.setBackgroundColor(Ui.NAVY);
        header.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        TextView back = Ui.text(this, "‹", 26, 0xFFFFFFFF, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(back);
        header.addView(Ui.text(this, "عن التطبيق", 18, 0xFFFFFFFF, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(header);

        ScrollView sc = new ScrollView(this);
        sc.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout inner = Ui.column(this);
        inner.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));

        LinearLayout top = card();
        LinearLayout topInner = Ui.column(this);
        topInner.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView logo = new ImageView(this);
        logo.setImageBitmap(icon());
        topInner.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 96)));
        TextView nm = Ui.text(this, "حسابات ميوس", 22, Ui.TEXT, true);
        nm.setGravity(Gravity.CENTER);
        nm.setPadding(0, Ui.dp(this, 10), 0, 0);
        topInner.addView(nm);
        TextView ver = Ui.text(this, "الإصدار " + Updater.versionName(this), 13, Ui.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        topInner.addView(ver);
        top.addView(topInner);
        inner.addView(top);

        LinearLayout rows = card();
        rows.addView(row("تصميم", "المحاسب القانوني أحمد توفيق", null));
        rows.addView(divider());
        rows.addView(row("المكان", "الإسكندرية", null));
        rows.addView(divider());
        rows.addView(row("موبايل", PHONE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + PHONE)));
            }
        }));
        rows.addView(divider());
        rows.addView(row("الإيميل", EMAIL, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + EMAIL)));
            }
        }));
        rows.addView(divider());
        rows.addView(row("GitHub", Updater.REPO, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + Updater.REPO)));
            }
        }));
        inner.addView(rows);

        LinearLayout upd = card();
        upd.addView(Ui.text(this, "التحديث", 16, Ui.TEXT, true));
        TextView btn = Ui.text(this, "ابحث عن تحديث", 15, 0xFFFFFFFF, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.fill(Ui.NAVY, 12, this));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 44));
        blp.topMargin = Ui.dp(this, 10);
        btn.setLayoutParams(blp);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                status.setText("بندوّر على تحديث…");
                Updater.check(AboutActivity.this, new Updater.Cb() {
                    @Override
                    public void onResult(final Updater.Release rel, final String error) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                status.setText(rel != null
                                        ? "فيه نسخة جديدة " + rel.version
                                        : (error != null ? error : "إنت على آخر إصدار"));
                            }
                        });
                    }
                });
            }
        });
        upd.addView(btn);
        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 8), 0, 0);
        upd.addView(status);
        inner.addView(upd);

        sc.addView(inner);
        root.addView(sc);
        setContentView(root);
    }

    private LinearLayout card() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.outline(0xFFFFFFFF, Ui.LINE, 16, this));
        int p = Ui.dp(this, 16);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);
        return c;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(Ui.LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.6f)));
        lp.topMargin = Ui.dp(this, 10);
        lp.bottomMargin = Ui.dp(this, 10);
        v.setLayoutParams(lp);
        return v;
    }

    private View row(String label, String value, View.OnClickListener click) {
        LinearLayout r = Ui.row(this);
        r.addView(Ui.text(this, label, 13, Ui.MUTED, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = Ui.text(this, value, 14, click == null ? Ui.TEXT : Ui.NAVY, click == null);
        v.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        if (click != null) {
            v.setOnClickListener(click);
        }
        r.addView(v);
        return r;
    }

    private Bitmap icon() {
        try {
            Drawable d = getResources().getDrawable(R.drawable.ic_launcher, getTheme());
            int s = Ui.dp(this, 96);
            Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            d.setBounds(0, 0, s, s);
            d.draw(c);
            return bmp;
        } catch (Throwable t) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        }
    }
}
