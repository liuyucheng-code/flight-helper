package com.laoxu.flightlog;

import android.graphics.Color;

/** 主题定义。所有颜色在运行时计算，不依赖资源文件，切换主题只需重建视图。 */
public class ThemeDef {

    public final String id;
    public final String name;
    public final boolean dark;
    public final int bg, surface, line, text, sub, accent, onAccent;

    public ThemeDef(String id, String name, boolean dark,
                    String bg, String surface, String line,
                    String text, String sub, String accent, String onAccent) {
        this.id = id;
        this.name = name;
        this.dark = dark;
        this.bg = Color.parseColor(bg);
        this.surface = Color.parseColor(surface);
        this.line = Color.parseColor(line);
        this.text = Color.parseColor(text);
        this.sub = Color.parseColor(sub);
        this.accent = Color.parseColor(accent);
        this.onAccent = Color.parseColor(onAccent);
    }

    /** accent 的淡底，用于"有记录"的格子与高亮卡片 */
    public int soft() {
        return Color.argb(dark ? 46 : 30, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    public int softStrong() {
        return Color.argb(dark ? 70 : 44, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    public static final ThemeDef[] ALL = new ThemeDef[]{
            new ThemeDef("night", "极夜蓝", true,
                    "#0A101C", "#15213A", "#1F2D47", "#E9EFFD", "#8296B8", "#3B82F6", "#FFFFFF"),
            new ThemeDef("obsidian", "曜石黑", true,
                    "#060708", "#12151A", "#1E232B", "#EEF1F5", "#7B8694", "#22D3A6", "#04150F"),
            new ThemeDef("dawn", "晨雾白", false,
                    "#F4F6FB", "#FFFFFF", "#DDE4F2", "#111A2E", "#78849C", "#2F6BFF", "#FFFFFF"),
            new ThemeDef("sunset", "落日橙", false,
                    "#FDF6EE", "#FFFAF4", "#ECDCCB", "#241A14", "#9C8878", "#EF6236", "#FFFFFF"),
            new ThemeDef("forest", "深林绿", true,
                    "#0A1410", "#13241C", "#1E3428", "#E6F2EA", "#7D9B8B", "#4ADE80", "#04150A"),
            new ThemeDef("violet", "紫霞", true,
                    "#0F0B18", "#1C1430", "#2B2044", "#EFE8FF", "#9A8BB8", "#A855F7", "#FFFFFF"),
            new ThemeDef("coral", "珊瑚粉", false,
                    "#FFF5F6", "#FFFFFF", "#F7DDE1", "#2A1418", "#A4808A", "#F43F5E", "#FFFFFF"),
            new ThemeDef("teal", "深海青", true,
                    "#06171A", "#0D2429", "#17383E", "#E3F5F5", "#6E9AA0", "#2DD4BF", "#03201F"),
            new ThemeDef("amber", "琥珀金", true,
                    "#14100A", "#221A0F", "#3A2C18", "#F7EDDC", "#A08A66", "#F5A524", "#1A1102"),
            new ThemeDef("mist", "晨雾灰", false,
                    "#F2F3F5", "#FFFFFF", "#E0E3E8", "#1A1D23", "#767C88", "#475569", "#FFFFFF"),
    };

    public static ThemeDef byId(String id) {
        if (id != null) {
            for (ThemeDef t : ALL) {
                if (t.id.equals(id)) return t;
            }
        }
        return ALL[0];
    }
}
