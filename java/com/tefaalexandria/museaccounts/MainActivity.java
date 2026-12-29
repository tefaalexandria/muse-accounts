package com.tefaalexandria.museaccounts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** شاشة الحسابات: كل حساب بكارت، ونسبة الاستخدام الأسبوعي بتاعته. */
public class MainActivity extends Activity {

    private LinearLayout cards;
    private TextView empty;
    private LinearLayout updateBar;
    private TextView updateText;
    private Updater.Release pending;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(build());
        String pt = getIntent() == null ? null : getIntent().getStringExtra("proxytest");
        if (pt != null) {
            ProxyTester.run(pt, "", "", new ProxyTester.Cb() {
                @Override
                public void done(String line) {
                    android.util.Log.i("PROXYTEST", "result: " + line);
                }
            });
        }
        Updater.check(this, new Updater.Cb() {
            @Override
            public void onResult(final Updater.Release rel, String error) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        showUpdate(rel);
                    }
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private View build() {
        LinearLayout root = Ui.column(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout header = Ui.row(this);
        header.setBackgroundColor(Ui.NAVY);
        header.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14));
        header.addView(Ui.text(this, "حسابات ميوس", 20, 0xFFFFFFFF, true));
        TextView ver = Ui.text(this, Updater.versionName(this), 12, 0xFFB9C6D4, false);
        ver.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), 0, 0);
        header.addView(ver);
        View spacer = new View(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        TextView menu = Ui.text(this, "⋮", 24, 0xFFFFFFFF, true);
        menu.setGravity(Gravity.CENTER);
        menu.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 6));
        menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PopupMenu pm = new PopupMenu(MainActivity.this, v);
                pm.getMenu().add(0, 1, 0, "عن التطبيق");
                pm.getMenu().add(0, 2, 1, "ابحث عن تحديث");
                pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        if (item.getItemId() == 1) {
                            startActivity(new Intent(MainActivity.this, AboutActivity.class));
                        } else {
                            checkManually();
                        }
                        return true;
                    }
                });
                pm.show();
            }
        });
        header.addView(menu);
        root.addView(header);

        updateBar = Ui.row(this);
        updateBar.setBackgroundColor(Ui.GREEN);
        updateBar.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        updateBar.setVisibility(View.GONE);
        updateText = Ui.text(this, "", 14, 0xFFFFFFFF, true);
        updateBar.addView(updateText);
        updateBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pending != null) {
                    Updater.install(MainActivity.this, pending, new Updater.Progress() {
                        @Override
                        public void onText(final String s) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    updateText.setText(s);
                                }
                            });
                        }
                    });
                }
            }
        });
        root.addView(updateBar);

        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sc.setLayoutParams(scLp);

        LinearLayout inner = Ui.column(this);
        inner.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        empty = Ui.text(this, "مفيش حسابات لسه.\nدوس «إضافة حساب» تحت وادخل بحسابك على ميوس.", 14, Ui.MUTED, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(0, Ui.dp(this, 40), 0, Ui.dp(this, 40));
        inner.addView(empty);
        cards = Ui.column(this);
        inner.addView(cards);
        sc.addView(inner);
        root.addView(sc);

        TextView add = Ui.text(this, "+ إضافة حساب", 16, 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.fill(Ui.NAVY, 14, this));
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 52));
        addLp.setMargins(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 12));
        add.setLayoutParams(addLp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editDialog(null);
            }
        });
        root.addView(add);

        return root;
    }

    private void checkManually() {
        updateText.setText("بندوّر على تحديث…");
        updateBar.setVisibility(View.VISIBLE);
        updateBar.setBackgroundColor(Ui.NAVY);
        Updater.check(this, new Updater.Cb() {
            @Override
            public void onResult(final Updater.Release rel, final String error) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (rel == null) {
                            updateText.setText(error != null ? error : "إنت على آخر إصدار");
                            updateBar.setBackgroundColor(error != null ? Ui.RED : Ui.NAVY);
                        } else {
                            showUpdate(rel);
                        }
                    }
                });
            }
        });
    }

    private void showUpdate(Updater.Release rel) {
        if (rel == null) {
            return;
        }
        pending = rel;
        updateBar.setBackgroundColor(Ui.GREEN);
        updateText.setText("فيه نسخة جديدة " + rel.version + " — دوس تحديث");
        updateBar.setVisibility(View.VISIBLE);
    }

    private void render() {
        List<Account> list = Store.get(this).all();
        cards.removeAllViews();
        empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        for (int i = 0; i < list.size(); i++) {
            cards.addView(card(list.get(i)));
        }
    }

    private View card(final Account a) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.outline(0xFFFFFFFF, Ui.LINE, 16, this));
        int p = Ui.dp(this, 14);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 10);
        card.setLayoutParams(lp);

        LinearLayout top = Ui.row(this);
        top.addView(Ui.text(this, a.label, 17, Ui.TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (a.hasProxy()) {
            TextView chip = Ui.text(this, "بروكسي", 11, 0xFFFFFFFF, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.fill(Ui.GOLD, 10, this));
            chip.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2));
            top.addView(chip);
        }
        card.addView(top);

        UsageReader.Result r = null;
        if (a.usage != null && !a.usage.isEmpty()) {
            r = UsageReader.parse(a.usage);
        }
        boolean ok = r != null && r.found();
        String line = r == null ? "الأسبوعي: غير متاح" : r.summary();
        if (ok && r.remainingPct != null) {
            line = line + "   ·   فاضل " + r.remainingPct + "%";
        }
        TextView usage = Ui.text(this, line, 15, ok ? Ui.NAVY : Ui.MUTED, ok);
        usage.setPadding(0, Ui.dp(this, 8), 0, 0);
        usage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showRaw(a);
                return true;
            }
        });
        card.addView(usage);

        TextView when = Ui.text(this, a.usageAt > 0
                ? "آخر قراءة: " + DateUtils.getRelativeTimeSpanString(a.usageAt, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS)
                : "لسه ما قريتش", 12, Ui.MUTED, false);
        card.addView(when);

        LinearLayout actions = Ui.row(this);
        actions.setPadding(0, Ui.dp(this, 12), 0, 0);

        TextView open = pill("فتح", Ui.NAVY, 0xFFFFFFFF, false);
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(a);
            }
        });
        actions.addView(open, weight());

        TextView edit = pill("تعديل", 0xFFFFFFFF, Ui.NAVY, true);
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editDialog(a);
            }
        });
        LinearLayout.LayoutParams elp = weight();
        elp.leftMargin = Ui.dp(this, 8);
        actions.addView(edit, elp);

        TextView del = pill("حذف", 0xFFFFFFFF, Ui.RED, true);
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete(a);
            }
        });
        LinearLayout.LayoutParams dlp = weight();
        dlp.leftMargin = Ui.dp(this, 8);
        actions.addView(del, dlp);

        card.addView(actions);
        return card;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f);
    }

    private TextView pill(String text, int bg, int fg, boolean stroke) {
        TextView t = Ui.text(this, text, 14, fg, true);
        t.setGravity(Gravity.CENTER);
        if (stroke) {
            t.setBackground(Ui.outline(bg, fg, 12, this));
        } else {
            t.setBackground(Ui.fill(bg, 12, this));
        }
        return t;
    }

    private void open(Account a) {
        Intent i = new Intent(this, AccountActivity.class);
        i.putExtra(AccountActivity.EXTRA_ID, a.id);
        startActivity(i);
    }

    private void confirmDelete(final Account a) {
        new AlertDialog.Builder(this)
                .setMessage("تحذف «" + a.label + "»؟ الحساب هيتشال من التطبيق، وميوس مش هيتأثر.")
                .setPositiveButton("حذف", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        Store.get(MainActivity.this).remove(a.id);
                        render();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showRaw(Account a) {
        StringBuilder sb = new StringBuilder();
        sb.append("الإصدار ").append(Updater.versionName(this)).append("\n\n");
        if (a.usage == null || a.usage.isEmpty()) {
            sb.append("مفيش قراءة محفوظة.");
        } else {
            try {
                JSONArray items = new JSONObject(a.usage).optJSONArray("items");
                int shown = 0;
                for (int i = 0; items != null && i < items.length() && shown < 25; i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it == null) {
                        continue;
                    }
                    String t = it.optString("t", "");
                    if (!t.matches(".*\\d.*")) {
                        continue;
                    }
                    sb.append("• ").append(t).append("\n   ← ").append(it.optString("l", "")).append("\n");
                    shown++;
                }
                if (shown == 0) {
                    sb.append("الصفحة مفيهاش أرقام مفهومة.");
                }
            } catch (Throwable t) {
                sb.append("القراءة المحفوظة مش مفهومة.");
            }
        }
        new AlertDialog.Builder(this).setTitle("اللي اتقرا من الصفحة").setMessage(sb.toString())
                .setPositiveButton("تمام", null).show();
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 12, Ui.MUTED, false);
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        return t;
    }

    private EditText field(String hint, String value, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setTextSize(14);
        e.setSingleLine(true);
        e.setInputType(password
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT);
        return e;
    }

    private void editDialog(final Account acc) {
        final boolean isNew = acc == null;
        LinearLayout box = Ui.column(this);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 4), p, 0);

        box.addView(label("اسم الحساب"));
        final EditText name = field("مثال: حساب العمل", isNew ? "" : acc.label, false);
        box.addView(name);

        box.addView(label("البروكسي — اختياري (host:port)"));
        final EditText proxy = field("مثال: 41.0.0.1:8080", isNew ? "" : acc.proxyHost, false);
        box.addView(proxy);

        LinearLayout testRow = Ui.row(this);
        testRow.setPadding(0, Ui.dp(this, 8), 0, 0);

        final TextView test = Ui.text(this, "جرّب البروكسي", 13, Ui.NAVY, true);
        test.setGravity(Gravity.CENTER);
        test.setBackground(Ui.outline(0xFFFFFFFF, Ui.NAVY, 12, this));
        test.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        testRow.addView(test, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView direct = Ui.text(this, "جرّب النت", 13, Ui.NAVY, true);
        direct.setGravity(Gravity.CENTER);
        direct.setBackground(Ui.outline(0xFFFFFFFF, Ui.NAVY, 12, this));
        direct.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.leftMargin = Ui.dp(this, 8);
        testRow.addView(direct, dlp);
        box.addView(testRow);

        final TextView testResult = Ui.text(this, "", 12, Ui.MUTED, false);
        testResult.setPadding(0, Ui.dp(this, 8), 0, 0);
        box.addView(testResult);

        direct.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testResult.setTextColor(Ui.MUTED);
                testResult.setText("بنجرب النت من غير بروكسي…");
                ProxyTester.runDirect(new ProxyTester.Cb() {
                    @Override
                    public void done(final String line) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                testResult.setText(line);
                                testResult.setTextColor(line.startsWith("النت شغال") ? Ui.GREEN : Ui.RED);
                            }
                        });
                    }
                });
            }
        });

        box.addView(label("اسم المستخدم للبروكسي — اختياري"));
        final EditText user = field("", isNew ? "" : acc.proxyUser, false);
        box.addView(user);

        box.addView(label("كلمة سر البروكسي — اختياري"));
        final EditText pass = field("", isNew ? "" : acc.proxyPass, true);
        box.addView(pass);

        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testResult.setTextColor(Ui.MUTED);
                testResult.setText("بنجرب البروكسي…");
                ProxyTester.run(proxy.getText().toString(), user.getText().toString(),
                        pass.getText().toString(), new ProxyTester.Cb() {
                            @Override
                            public void done(final String line) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        testResult.setText(line);
                                        testResult.setTextColor(line.startsWith("IP:") ? Ui.GREEN : Ui.RED);
                                    }
                                });
                            }
                        });
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(isNew ? "إضافة حساب" : "تعديل الحساب")
                .setView(box)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nm = name.getText().toString().trim();
                Account target;
                if (isNew) {
                    if (nm.isEmpty()) {
                        nm = "حساب " + (Store.get(MainActivity.this).all().size() + 1);
                    }
                    target = Store.get(MainActivity.this).add(nm);
                } else {
                    target = Store.get(MainActivity.this).byId(acc.id);
                    if (target == null) {
                        dlg.dismiss();
                        return;
                    }
                    if (!nm.isEmpty()) {
                        target.label = nm;
                    }
                }
                target.proxyHost = proxy.getText().toString().trim();
                target.proxyUser = user.getText().toString().trim();
                target.proxyPass = pass.getText().toString();
                Store.get(MainActivity.this).save(target);
                dlg.dismiss();
                render();
                if (isNew) {
                    open(target);
                }
            }
        });
    }
}
