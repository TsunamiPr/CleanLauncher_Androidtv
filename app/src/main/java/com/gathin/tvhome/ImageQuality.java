package com.gathin.tvhome;

import android.content.Context;

/**
 * "Sharp images" (Launcher settings): for boxes whose UI looks soft next to a TV running the same launcher. Wallpapers
 * are decoded in 32-bit colour instead of 16-bit, and app icons and banner tiles are drawn from higher-resolution art
 * than the box's low dpi would pick. Costs a little more memory.
 */
final class ImageQuality {
    static final String KEY = "image_sharp";
    /** Read once when Home starts and after every settings change, like {@link TileStyle#current}. */
    static boolean sharp = false;

    private ImageQuality() { }

    static boolean load(Context ctx) {
        return ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getBoolean(KEY, false);
    }
}
