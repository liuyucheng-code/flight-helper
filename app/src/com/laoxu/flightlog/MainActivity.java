package com.laoxu.flightlog;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int REQ_EXPORT = 1001;
    private static final int REQ_IMPORT = 1002;

    private Store store;
    private ThemeDef theme;

    private Calendar today = Calendar.getInstance();
    private int viewY, viewM;

    private final Map<String, DayView> dayViews = new HashMap<String, DayView>();
    private final TextView[] statValue = new TextView[4];
    private TextView monthTitle;
    private TextView todayBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        theme = ThemeDef.byId(getSharedPreferences("flightlog", MODE_PRIVATE).getString("theme", "night"));

        today = Calendar.getInstance();
        viewY = today.get(Calendar.YEAR);
        viewM = today.get(Calendar.MONTH);

        rebuild();
    }

    /* ========================= 主题与重建 ========================= */

    private void selectTheme(ThemeDef t) {
        theme = t;
        getSharedPreferences("flightlog", MODE_PRIVATE).edit().putString("theme", t.id).apply();
        rebuild();
    }

    private void rebuild() {
        dayViews.clear();
        for (int i = 0; i < statValue.length; i++) statValue[i] = null;
        setContentView(buildRoot());
        applySystemBars();
    }

    private void applySystemBars() {
        Window w = getWindow();
        w.setStatusBarColor(theme.bg);
        w.setNavigationBarColor(theme.bg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (theme.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    /* ========================= 根布局 ========================= */

    private View buildRoot() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.bg);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(8), dp(18), dp(26));
        scroll.addView(root, new ViewGroup.LayoutParams(MATCH, WRAP));
        root.addView(buildHeader());
        root.addView(buildMonthBar());
        root.addView(buildWeekHead());
        root.addView(buildCalendar());
        root.addView(buildHint());
        root.addView(buildStatsTitle());
        root.addView(buildStats());
        return scroll;
    }

    private View buildHeader() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(MATCH, dp(56)));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("航班助手");
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(theme.text);
        titleBox.addView(title);

        TextView sub = new TextView(this);
        sub.setText("FLIGHTLOG");
        sub.setTextSize(9);
        sub.setLetterSpacing(0.18f);
        sub.setTextColor(theme.sub);
        titleBox.addView(sub);

        bar.addView(titleBox, new LinearLayout.LayoutParams(WRAP, WRAP));
        bar.addView(space(), new LinearLayout.LayoutParams(0, 1, 1f));

        FrameLayout themeBtn = new FrameLayout(this);
        themeBtn.setBackground(themeButtonBg());
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showThemePicker();
            }
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(dp(38), dp(38));
        tlp.rightMargin = dp(8);
        bar.addView(themeBtn, tlp);

        TextView more = new TextView(this);
        more.setText("⋯");
        more.setTextSize(22);
        more.setTextColor(theme.sub);
        more.setGravity(Gravity.CENTER);
        more.setBackground(rounded(theme.surface, theme.line, 13));
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu();
            }
        });
        bar.addView(more, new LinearLayout.LayoutParams(dp(38), dp(38)));

        return bar;
    }

    private android.graphics.drawable.Drawable themeButtonBg() {
        GradientDrawable base = new GradientDrawable();
        base.setShape(GradientDrawable.RECTANGLE);
        base.setCornerRadius(dp(13));
        base.setColor(theme.surface);
        base.setStroke(Math.max(1, dp(1)), theme.line);

        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(theme.soft());

        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(theme.accent);

        LayerDrawable ld = new LayerDrawable(new android.graphics.drawable.Drawable[]{base, ring, dot});
        ld.setLayerInset(1, dp(7), dp(7), dp(7), dp(7));
        ld.setLayerInset(2, dp(12), dp(12), dp(12), dp(12));
        return ld;
    }

    private View buildMonthBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(MATCH, dp(46)));

        TextView prev = navButton("‹");
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                viewM--;
                if (viewM < 0) {
                    viewM = 11;
                    viewY--;
                }
                renderCalendarCells();
            }
        });

        TextView next = navButton("›");
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                viewM++;
                if (viewM > 11) {
                    viewM = 0;
                    viewY++;
                }
                renderCalendarCells();
            }
        });

        monthTitle = new TextView(this);
        TextView mt = monthTitle;
        mt.setTextSize(16.5f);
        mt.setTypeface(Typeface.DEFAULT_BOLD);
        mt.setTextColor(theme.text);
        mt.setPadding(dp(4), 0, dp(4), 0);

        todayBtn = new TextView(this);
        todayBtn.setText("今天");
        todayBtn.setTextSize(12.5f);
        todayBtn.setTypeface(Typeface.DEFAULT_BOLD);
        todayBtn.setGravity(Gravity.CENTER);
        todayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = Calendar.getInstance();
                viewY = c.get(Calendar.YEAR);
                viewM = c.get(Calendar.MONTH);
                renderCalendarCells();
            }
        });

        bar.addView(prev);
        bar.addView(mt);
        bar.addView(next);
        bar.addView(space(), new LinearLayout.LayoutParams(0, 1, 1f));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(WRAP, dp(30));
        bar.addView(todayBtn, blp);
        return bar;
    }

    private TextView navButton(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(20);
        t.setTextColor(theme.sub);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(32), dp(30)));
        t.setPadding(0, 0, 0, dp(4));
        return t;
    }

    private View buildWeekHead() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(MATCH, dp(26));
        row.setLayoutParams(rlp);
        String[] w = {"一", "二", "三", "四", "五", "六", "日"};
        for (int i = 0; i < 7; i++) {
            TextView t = new TextView(this);
            t.setText(w[i]);
            t.setTextSize(11.5f);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(i >= 5 ? applyAlpha(theme.sub, 0.6f) : theme.sub);
            row.addView(t, new LinearLayout.LayoutParams(0, MATCH, 1f));
        }
        return row;
    }

    private LinearLayout calendarBox;

    private View buildCalendar() {
        calendarBox = new LinearLayout(this);
        calendarBox.setOrientation(LinearLayout.VERTICAL);
        calendarBox.setLayoutParams(new LinearLayout.LayoutParams(MATCH, WRAP));
        renderCalendarCells();
        return calendarBox;
    }

    /* ========================= 日历渲染 ========================= */

    private void renderCalendarCells() {
        calendarBox.removeAllViews();
        dayViews.clear();

        if (monthTitle != null) monthTitle.setText(viewY + "年" + (viewM + 1) + "月");

        if (todayBtn != null) {
            Calendar now = Calendar.getInstance();
            boolean cur = viewY == now.get(Calendar.YEAR) && viewM == now.get(Calendar.MONTH);
            boolean dark = theme.dark;
            todayBtn.setTextColor(cur ? theme.accent : theme.sub);
            todayBtn.setBackground(rounded(cur ? theme.soft() : theme.surface,
                    cur ? Color.TRANSPARENT : theme.line, 15));
        }

        Calendar first = Calendar.getInstance();
        first.set(viewY, viewM, 1);
        int lead = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 周一=0
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int cellW = (screenW - dp(36)) / 7;
        int cellH = (int) (cellW * 1.18f);

        Calendar now = Calendar.getInstance();
        int todayK = now.get(Calendar.YEAR) * 10000 + now.get(Calendar.MONTH) * 100 + now.get(Calendar.DAY_OF_MONTH);

        int idx = 0;
        for (int row = 0; row < 6; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setLayoutParams(new LinearLayout.LayoutParams(MATCH, cellH));
            for (int col = 0; col < 7; col++) {
                int dateNum = idx - lead + 1;
                View cell;
                if (dateNum >= 1 && dateNum <= daysInMonth) {
                    final String key = key(viewY, viewM, dateNum);
                    DayView dv = new DayView(this);
                    boolean isToday = (viewY * 10000 + viewM * 100 + dateNum) == todayK;
                    dv.bind(key, dateNum, store.getCount(key), isToday, theme, deltaListener);
                    dayViews.put(key, dv);
                    cell = dv;
                } else {
                    cell = new View(this);
                }
                line.addView(cell, new LinearLayout.LayoutParams(0, MATCH, 1f));
                idx++;
            }
            calendarBox.addView(line, new LinearLayout.LayoutParams(MATCH, cellH));
            if ((row + 1) * 7 >= lead + daysInMonth && row >= 4) break;
        }
    }

    private final DayView.Listener deltaListener = new DayView.Listener() {
        @Override
        public void onDelta(String key, int delta) {
            int cur = store.getCount(key);
            int next = Math.max(0, cur + delta);
            if (next == cur) return;
            store.setCount(key, next);
            DayView dv = dayViews.get(key);
            if (dv != null) dv.setCount(next);
            refreshStats();
        }
    };

    /* ========================= 统计 ========================= */

    private View buildHint() {
        TextView t = new TextView(this);
        t.setText("轻点日期 +1　·　长按日期 −1");
        t.setTextSize(11);
        t.setTextColor(applyAlpha(theme.sub, 0.85f));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(14), 0, dp(10));
        return t;
    }

    private View buildStatsTitle() {
        TextView t = new TextView(this);
        t.setText("飞行统计");
        t.setTextSize(11);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.15f);
        t.setTextColor(theme.sub);
        t.setPadding(dp(2), dp(6), 0, dp(10));
        return t;
    }

    private View buildStats() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        String[] labels = {"本周起飞", "本月起飞", "本年起飞", "距上次起飞"};
        for (int i = 0; i < 4; i++) {
            boolean hi = (i == 0);
            LinearLayout card = makeCard(labels[i], hi, i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
            lp.rightMargin = (i % 2 == 0) ? dp(10) : 0;
            lp.topMargin = (i >= 2) ? dp(10) : 0;
            card.setLayoutParams(lp);
            if (i < 2) row1.addView(card);
            else row2.addView(card);
        }
        col.addView(row1);
        col.addView(row2);
        refreshStats();
        return col;
    }

    private LinearLayout makeCard(String label, boolean hi, int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(12));
        card.setBackground(hi ? rounded(theme.soft(), Color.TRANSPARENT, 17)
                : rounded(theme.surface, theme.line, 17));

        TextView v = new TextView(this);
        v.setTextSize(24);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(hi ? theme.accent : theme.text);
        v.setIncludeFontPadding(false);

        TextView k = new TextView(this);
        k.setText(label);
        k.setTextSize(11.5f);
        k.setTextColor(hi ? applyAlpha(theme.accent, 0.8f) : theme.sub);
        k.setPadding(0, dp(5), 0, 0);

        card.addView(v);
        card.addView(k);
        statValue[index] = v;
        return card;
    }

    private void refreshStats() {
        Store.Stats s = store.stats();
        setStat(0, String.valueOf(s.week), "次");
        setStat(1, String.valueOf(s.month), "次");
        setStat(2, String.valueOf(s.year), "次");
        setStat(3, s.lastText, s.lastUnit);
    }

    private void setStat(int i, String num, String unit) {
        TextView v = statValue[i];
        if (v == null) return;
        SpannableStringBuilder sb = new SpannableStringBuilder(num);
        if (!num.matches("[0-9]+")) {
            sb.setSpan(new RelativeSizeSpan(0.72f), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (unit != null && unit.length() > 0) {
            int start = sb.length();
            sb.append(unit);
            sb.setSpan(new RelativeSizeSpan(0.46f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(applyAlpha(theme.sub, 0.95f)), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        v.setText(sb);
    }

    /* ========================= 主题选择面板 ========================= */

    private void showThemePicker() {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(20), dp(10), dp(20), dp(26));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(theme.surface);
        float r = dp(26);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(bg);

        View handle = new View(this);
        GradientDrawable hg = new GradientDrawable();
        hg.setColor(applyAlpha(theme.sub, 0.4f));
        hg.setCornerRadius(dp(2));
        handle.setBackground(hg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(36), dp(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = dp(16);
        sheet.addView(handle, hlp);

        TextView t = new TextView(this);
        t.setText("选择主题");
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(theme.text);
        t.setPadding(0, 0, 0, dp(14));
        sheet.addView(t);

        for (int i = 0; i < ThemeDef.ALL.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(MATCH, WRAP);
            rlp.bottomMargin = dp(9);
            row.setLayoutParams(rlp);

            row.addView(themeItem(dlg, ThemeDef.ALL[i]), itemParams(true));
            if (i + 1 < ThemeDef.ALL.length) {
                row.addView(themeItem(dlg, ThemeDef.ALL[i + 1]), itemParams(false));
            } else {
                View filler = new View(this);
                row.addView(filler, itemParams(false));
            }
            sheet.addView(row);
        }

        dlg.setContentView(sheet);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(MATCH, WRAP);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.55f;
            w.setAttributes(lp);
        }
        dlg.show();
    }

    private LinearLayout.LayoutParams itemParams(boolean left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        if (left) lp.rightMargin = dp(9);
        return lp;
    }

    private View themeItem(final Dialog dlg, final ThemeDef td) {
        boolean on = td.id.equals(theme.id);

        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(12), dp(11), dp(12), dp(11));
        item.setBackground(rounded(on ? theme.soft() : theme.surface,
                on ? theme.accent : theme.line, 14, on ? 2 : 1));

        GradientDrawable dotBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{td.accent, td.bg});
        dotBg.setShape(GradientDrawable.OVAL);
        View dot = new View(this);
        dot.setBackground(dotBg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(22), dp(22));
        dlp.rightMargin = dp(10);
        item.addView(dot, dlp);

        TextView name = new TextView(this);
        name.setText(td.name);
        name.setTextSize(13);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(theme.text);
        item.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView check = new TextView(this);
        check.setText("✓");
        check.setTextSize(13);
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setTextColor(theme.accent);
        check.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        item.addView(check);

        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                selectTheme(td);
            }
        });
        return item;
    }

    /* ========================= 菜单 / 导入导出 ========================= */

    private int dlgTheme() {
        return theme.dark ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
    }

    private void showMenu() {
        String[] items = {"导出备份", "导入备份", "清空所有记录"};
        new AlertDialog.Builder(this, dlgTheme())
                .setTitle("数据")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) doExport();
                        else if (which == 1) doImport();
                        else confirmClear();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void doExport() {
        String name = "航班助手备份-" + new SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(new Date()) + ".json";
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(i, REQ_EXPORT);
        } catch (Exception e) {
            toast("没有可用的文件管理器");
        }
    }

    private void doImport() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Exception e) {
            toast("没有可用的文件管理器");
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(this, dlgTheme())
                .setTitle("清空所有记录？")
                .setMessage("清空后无法恢复，建议先导出备份。")
                .setPositiveButton("清空", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        store.clearAll();
                        rebuild();
                        toast("已清空");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == REQ_EXPORT) {
            try {
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os == null) throw new Exception("无法打开文件");
                os.write(store.exportJson().getBytes("UTF-8"));
                os.flush();
                os.close();
                toast("已导出 " + store.dayCount() + " 天记录");
            } catch (Exception e) {
                toast("导出失败：" + e.getMessage());
            }
        } else if (requestCode == REQ_IMPORT) {
            final String content;
            try {
                InputStream is = getContentResolver().openInputStream(uri);
                if (is == null) throw new Exception("无法读取文件");
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                is.close();
                content = new String(bos.toByteArray(), "UTF-8");
            } catch (Exception e) {
                toast("读取失败：" + e.getMessage());
                return;
            }
            new AlertDialog.Builder(this, dlgTheme())
                    .setTitle("导入备份？")
                    .setMessage("将覆盖当前所有记录。")
                    .setPositiveButton("导入", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            try {
                                int days = store.importJson(content);
                                rebuild();
                                toast("已导入 " + days + " 天记录");
                            } catch (Exception e) {
                                toast("导入失败：" + e.getMessage());
                            }
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        }
    }

    /* ========================= 工具 ========================= */

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static String key(int y, int m, int d) {
        return String.format(Locale.CHINA, "%04d-%02d-%02d", y, m + 1, d);
    }

    private View space() {
        return new View(this);
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp) {
        return rounded(fill, stroke, radiusDp, 1);
    }

    private GradientDrawable rounded(int fill, int stroke, float radiusDp, int strokeWidthDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != Color.TRANSPARENT) g.setStroke(Math.max(1, dp(strokeWidthDp)), stroke);
        return g;
    }

    private int applyAlpha(int color, float a) {
        return Color.argb((int) (255 * a), Color.red(color), Color.green(color), Color.blue(color));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private int sp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                getResources().getDisplayMetrics()));
    }
}
