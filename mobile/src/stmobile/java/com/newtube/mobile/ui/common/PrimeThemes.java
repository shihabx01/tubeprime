package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/**
 * TubePrime Theme Studio: Flow-inspired curated one-tap themes combining
 * {@link ThemeMode}, {@link Accent}, {@link SheetGlass}, {@link NavStyle}, and {@link YouTubeMode}.
 */
public final class PrimeThemes {
    private static final String PREFS = "tubeprime_themes";
    private static final String KEY_PRESET = "preset_id";

    public static final String CRIMSON_GLASS = "crimson_glass";
    public static final String FLOW_OCEAN = "flow_ocean";
    public static final String AMOLED_OBSIDIAN = "amoled_obsidian";
    public static final String EMERALD_FLOW = "emerald_flow";
    public static final String VIOLET_NEBULA = "violet_nebula";
    public static final String SUNSET_GLOW = "sunset_glow";
    public static final String SAKURA_MIST = "sakura_mist";
    public static final String CRISP_LIGHT = "crisp_light";
    public static final String CLASSIC_DARK = "classic_dark";

    public static final String[] IDS = {
            CRIMSON_GLASS, FLOW_OCEAN, AMOLED_OBSIDIAN, EMERALD_FLOW,
            VIOLET_NEBULA, SUNSET_GLOW, SAKURA_MIST, CRISP_LIGHT, CLASSIC_DARK
    };

    public static final String[] LABELS = {
            "TubePrime Crimson Glass",
            "Flow Midnight Ocean",
            "AMOLED Pure Black",
            "Emerald Flow",
            "Violet Nebula",
            "Sunset Glow",
            "Sakura Mist",
            "Crisp Light Glass",
            "Clean YouTube Classic"
    };

    public static final String[] DESCRIPTIONS = {
            "Dark liquid glass · Crimson accent · Floating nav",
            "Flow signature ocean blue · Glassy frosted nav",
            "Pure OLED black sheets · Minimal jelly nav",
            "Dark liquid glass · Jade emerald · Glassy nav",
            "Deep amethyst purple · Mist blur sheets",
            "Warm sunset orange · Minimal jelly nav",
            "Sakura pink accent · Mist blur · Glassy nav",
            "Clean daylight surface · Ocean blue accent",
            "Flat docked bar · Square classic video cards"
    };

    private PrimeThemes() {
    }

    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @NonNull
    public static String current(@NonNull Context context) {
        return prefs(context).getString(KEY_PRESET, CRIMSON_GLASS);
    }

    @NonNull
    public static String currentLabel(@NonNull Context context) {
        String id = current(context);
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return LABELS[i];
        }
        return LABELS[0];
    }

    /** Applies a curated Flow + MeeTube theme preset in one tap. */
    public static void apply(@NonNull Context context, @NonNull String presetId) {
        prefs(context).edit().putString(KEY_PRESET, presetId).apply();
        // Accent indices from Accent.java:
        // 0=Ember, 1=Sakura, 2=Sunset, 3=Honey, 4=Jade, 5=Ocean, 6=Amethyst, 7=Pearl
        switch (presetId) {
            case FLOW_OCEAN:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 5);
                SheetGlass.setStyle(context, SheetGlass.STYLE_GLASS);
                NavStyle.setStyle(context, NavStyle.GLASSY);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case AMOLED_OBSIDIAN:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 0);
                SheetGlass.setStyle(context, SheetGlass.STYLE_AMOLED);
                NavStyle.setStyle(context, NavStyle.JELLY);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case EMERALD_FLOW:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 4);
                SheetGlass.setStyle(context, SheetGlass.STYLE_GLASS);
                NavStyle.setStyle(context, NavStyle.GLASSY);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case VIOLET_NEBULA:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 6);
                SheetGlass.setStyle(context, SheetGlass.STYLE_MIST);
                NavStyle.setStyle(context, NavStyle.MEETUBE);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case SUNSET_GLOW:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 2);
                SheetGlass.setStyle(context, SheetGlass.STYLE_GLASS);
                NavStyle.setStyle(context, NavStyle.JELLY);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case SAKURA_MIST:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 1);
                SheetGlass.setStyle(context, SheetGlass.STYLE_MIST);
                NavStyle.setStyle(context, NavStyle.GLASSY);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case CRISP_LIGHT:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 5);
                SheetGlass.setStyle(context, SheetGlass.STYLE_GLASS);
                NavStyle.setStyle(context, NavStyle.MEETUBE);
                ThemeMode.set(context, ThemeMode.LIGHT);
                break;
            case CLASSIC_DARK:
                YouTubeMode.setOn(context, true);
                Accent.set(context, 0);
                SheetGlass.setStyle(context, SheetGlass.STYLE_AMOLED);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
            case CRIMSON_GLASS:
            default:
                YouTubeMode.setOn(context, false);
                Accent.set(context, 0);
                SheetGlass.setStyle(context, SheetGlass.STYLE_GLASS);
                NavStyle.setStyle(context, NavStyle.MEETUBE);
                ThemeMode.set(context, ThemeMode.DARK);
                break;
        }
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).recreate();
        }
    }
}
