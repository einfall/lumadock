package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

/** Optional app-tile appearance. Missing keys retain every existing banner and layout default. */
final class TileStyle {
    static final String SHAPE = "tile_shape", CORNER = "tile_corner_dp",
            SIZE = "tile_size_percent", SPACING = "tile_spacing_dp";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, 0);
    }

    static String shape(Context context) {
        return TileLayoutPolicy.shape(prefs(context).getString(SHAPE, "banner"));
    }

    static int cornerDp(Context context) {
        return TileLayoutPolicy.corner(prefs(context).getInt(CORNER, TileLayoutPolicy.DEFAULT_CORNER));
    }

    static int sizePercent(Context context) {
        return TileLayoutPolicy.size(prefs(context).getInt(SIZE, TileLayoutPolicy.DEFAULT_SIZE));
    }

    static int spacingDp(Context context) {
        return TileLayoutPolicy.spacing(prefs(context).getInt(SPACING, TileLayoutPolicy.DEFAULT_SPACING));
    }

    static boolean icons(Context context) { return !"banner".equals(shape(context)); }

    static boolean customLayout(Context context) {
        return icons(context) || sizePercent(context) != TileLayoutPolicy.DEFAULT_SIZE
                || spacingDp(context) != TileLayoutPolicy.DEFAULT_SPACING;
    }

    static float radius(Context context, int width, int height, float density) {
        return TileLayoutPolicy.radius(shape(context), cornerDp(context), width, height, density);
    }
}
