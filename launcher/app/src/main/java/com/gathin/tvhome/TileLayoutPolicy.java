package com.gathin.tvhome;

/** Tile geometry independent of Android; unchanged values retain the original banner layout. */
final class TileLayoutPolicy {
    static final int DEFAULT_CORNER = 16, DEFAULT_SIZE = 100, DEFAULT_SPACING = 16;
    // Advanced focus targets 1.12; its 1.4-tension bounce peaks at approximately 1.1285.
    static final float MAX_FOCUS_SCALE = 1.13f;

    static String shape(String value) {
        return "square".equals(value) || "circle".equals(value) ? value : "banner";
    }

    static int corner(int value) { return Math.max(0, Math.min(60, value)); }
    static int size(int value) { return Math.max(50, Math.min(125, value)); }
    static int spacing(int value) { return Math.max(0, Math.min(48, value)); }

    static int height(int width, String shape) {
        return "banner".equals(shape(shape)) ? Math.round(width * 101f / 180f) : width;
    }

    static int padding(boolean dock, int spacing) {
        return Math.max(0, (dock ? 8 : 4) + (spacing(spacing) - DEFAULT_SPACING) / 2);
    }

    static int extra(boolean dock, int spacing) {
        return (dock ? 29 : 24) + 2 * padding(dock, spacing);
    }

    static int width(int legacy, int inner, int columns, float density, int percent, int spacing) {
        return width(legacy, inner, columns, density, percent, spacing, "banner");
    }

    static int width(int legacy, int inner, int columns, float density, int percent, int spacing, String shape) {
        percent = size(percent);
        spacing = spacing(spacing);
        float natural = "banner".equals(shape(shape)) ? 1f : .70f;
        int wanted = Math.max(1, Math.round(legacy * natural * percent / 100f));
        if (inner <= 0 || columns <= 0 || density <= 0) return wanted;
        int cell = inner / columns;
        // The old 80dp minimum can exceed a narrow eight-column cell. Keep legacy widths
        // exactly where they fit, but never let that floor force overlapping focused icons.
        if (percent == DEFAULT_SIZE && spacing == DEFAULT_SPACING && "banner".equals(shape(shape))
                && legacy * MAX_FOCUS_SCALE <= cell + .001f) return legacy;
        int fits = Math.max(1, (int) ((inner / columns - gap(legacy, inner, columns, spacing))
                / MAX_FOCUS_SCALE + .0001f));
        return Math.min(wanted, fits);
    }

    /** Extra space between zoom-safe artwork cells, with 16 retaining the previous row's gap. */
    static float gap(int legacy, int inner, int columns, int spacing) {
        float original = inner / Math.max(1, columns) - legacy * MAX_FOCUS_SCALE;
        // A formerly overlapping minimum-size tile has no positive legacy gap to scale.
        if (original <= 0) original = Math.max(1f, legacy * .04f);
        return original * spacing(spacing) / DEFAULT_SPACING;
    }

    static int pitch(int artwork, int legacy, int inner, int columns, int spacing) {
        return Math.max(1, (int) Math.ceil(artwork * MAX_FOCUS_SCALE
                + gap(legacy, inner, columns, spacing)));
    }

    static int inset(int inner, int columns, int pitch) {
        return Math.max(0, (inner - Math.max(1, columns) * pitch) / 2);
    }

    /** Center one row without changing RecyclerView's logical grid spans. */
    static int rowShift(int column, int columns, int inner, int pitch, boolean rtl) {
        float difference = pitch - inner / (float) Math.max(1, columns);
        int shift = Math.round((column - (columns - 1) / 2f) * difference);
        return rtl ? -shift : shift;
    }

    static int fitSquareRows(int width, int gridHeight, int rows, boolean title, boolean dock,
                             float density, int spacing) {
        if (gridHeight <= 0 || rows <= 0) return width;
        float reserved = (dock ? 18 + 30 + (title ? 104 : 0) : 12 + 16) * density;
        int fits = Math.max(1, Math.round((gridHeight - reserved) / (rows + 1)
                - extra(dock, spacing) * density));
        // Match the existing 85% floor: extra rows may scroll instead of making icons tiny.
        return Math.max(Math.round(width * .85f), Math.min(width, fits));
    }

    static float radius(String shape, int corner, int width, int height, float density) {
        if ("circle".equals(shape(shape))) return Math.min(width, height) / 2f;
        float scale = density <= 0 ? 1f : Math.min(1f, width / (180f * density));
        return Math.min(Math.min(width, height) / 2f, corner(corner) * density * scale);
    }
}
