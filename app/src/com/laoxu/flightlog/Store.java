package com.laoxu.flightlog;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * 本地存储。
 *
 * 数据结构（为后续扩展预留槽位）：
 * {
 *   "version": 1,
 *   "days": {
 *     "2026-12-04": { "count": 2, "items": [] }
 *   }
 * }
 * items 留给以后存每一次起飞的航班号 / 起降地 / 时刻 / 机型 / 备注，
 * 现在只维护 count，导入旧数据时补齐 items 空数组。
 */
public class Store {

    private static final String PREF = "flightlog";
    private static final String KEY = "data";
    public static final int VERSION = 1;

    private final SharedPreferences sp;
    private JSONObject root;

    public Store(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        root = parse(sp.getString(KEY, null));
    }

    private JSONObject parse(String s) {
        if (s != null) {
            try {
                JSONObject o = new JSONObject(s);
                if (o.optJSONObject("days") != null) return normalize(o);
            } catch (Exception ignored) {
            }
        }
        JSONObject o = new JSONObject();
        try {
            o.put("version", VERSION);
            o.put("days", new JSONObject());
        } catch (Exception ignored) {
        }
        return o;
    }

    /** 保证结构完整：version / days / 每条记录的 count + items 槽位 */
    private JSONObject normalize(JSONObject o) {
        try {
            o.put("version", VERSION);
            JSONObject days = o.optJSONObject("days");
            if (days == null) {
                days = new JSONObject();
                o.put("days", days);
            }
            List<String> keys = new ArrayList<String>();
            Iterator<String> it = days.keys();
            while (it.hasNext()) keys.add(it.next());
            for (String k : keys) {
                JSONObject d = days.optJSONObject(k);
                if (d == null) {
                    days.remove(k);
                    continue;
                }
                int c = d.optInt("count", 0);
                if (c <= 0) {
                    days.remove(k);
                    continue;
                }
                d.put("count", c);
                if (d.optJSONArray("items") == null) d.put("items", new org.json.JSONArray());
                days.put(k, d);
            }
        } catch (Exception ignored) {
        }
        return o;
    }

    private JSONObject daysObject() {
        JSONObject d = root.optJSONObject("days");
        if (d == null) {
            d = new JSONObject();
            try {
                root.put("days", d);
            } catch (Exception ignored) {
            }
        }
        return d;
    }

    public int getCount(String key) {
        JSONObject d = daysObject().optJSONObject(key);
        return d == null ? 0 : d.optInt("count", 0);
    }

    public void setCount(String key, int n) {
        try {
            JSONObject days = daysObject();
            if (n <= 0) {
                days.remove(key);
            } else {
                JSONObject d = days.optJSONObject(key);
                if (d == null) d = new JSONObject();
                d.put("count", n);
                if (d.optJSONArray("items") == null) d.put("items", new org.json.JSONArray());
                days.put(key, d);
            }
            save();
        } catch (Exception ignored) {
        }
    }

    private void save() {
        sp.edit().putString(KEY, root.toString()).apply();
    }

    public String exportJson() {
        try {
            JSONObject out = new JSONObject(root.toString());
            out.put("version", VERSION);
            out.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new java.util.Date()));
            out.put("app", "航班助手");
            return out.toString(2);
        } catch (Exception e) {
            return root.toString();
        }
    }

    /** 覆盖式导入，返回导入的天数 */
    public int importJson(String s) throws Exception {
        JSONObject o = new JSONObject(s);
        if (o.optJSONObject("days") == null) throw new Exception("文件里没有 days 字段");
        root = normalize(o);
        save();
        return daysObject().length();
    }

    public int dayCount() {
        return daysObject().length();
    }

    public void clearAll() {
        JSONObject o = new JSONObject();
        try {
            o.put("version", VERSION);
            o.put("days", new JSONObject());
        } catch (Exception ignored) {
        }
        root = o;
        save();
    }

    public static class Stats {
        public int week, month, year, total;
        public String lastText = "—";
        public String lastUnit = "";
    }

    /** 本周（周一起）/ 本月 / 本年 / 距上次起飞 */
    public Stats stats() {
        Stats st = new Stats();
        Calendar now = Calendar.getInstance();
        int ny = now.get(Calendar.YEAR);
        int nm = now.get(Calendar.MONTH);
        int nd = now.get(Calendar.DAY_OF_MONTH);

        Calendar monday = Calendar.getInstance();
        monday.set(ny, nm, nd);
        int dow = (monday.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 周一=0
        monday.add(Calendar.DAY_OF_MONTH, -dow);
        monday.set(Calendar.HOUR_OF_DAY, 0);
        monday.set(Calendar.MINUTE, 0);
        monday.set(Calendar.SECOND, 0);
        monday.set(Calendar.MILLISECOND, 0);

        Calendar today0 = Calendar.getInstance();
        today0.set(ny, nm, nd, 0, 0, 0);
        today0.set(Calendar.MILLISECOND, 0);

        Calendar last = null;
        JSONObject days = daysObject();
        Iterator<String> it = days.keys();
        while (it.hasNext()) {
            String k = it.next();
            String[] p = k.split("-");
            if (p.length != 3) continue;
            int y, m, d;
            try {
                y = Integer.parseInt(p[0]);
                m = Integer.parseInt(p[1]) - 1;
                d = Integer.parseInt(p[2]);
            } catch (Exception e) {
                continue;
            }
            int c = days.optJSONObject(k) == null ? 0 : days.optJSONObject(k).optInt("count", 0);
            if (c <= 0) continue;

            Calendar c1 = Calendar.getInstance();
            c1.set(y, m, d, 0, 0, 0);
            c1.set(Calendar.MILLISECOND, 0);

            st.total += c;
            if (y == ny) st.year += c;
            if (y == ny && m == nm) st.month += c;
            if (!c1.before(monday)) st.week += c;
            if (!c1.after(today0)) {
                if (last == null || c1.after(last)) last = c1;
            }
        }

        if (last != null) {
            long diff = (today0.getTimeInMillis() - last.getTimeInMillis()) / 86400000L;
            if (diff <= 0) {
                st.lastText = "今天";
                st.lastUnit = "";
            } else {
                st.lastText = String.valueOf(diff);
                st.lastUnit = "天前";
            }
        }
        return st;
    }
}
