package com.gathin.tvhome;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Compact icon geometry and ink for the optional minimal top bar. */
final class TopBarStyle {
    static final String MINIMAL = "top_bar_minimal";
    static final int FOCUSED_INK = 0xFFF4FAFF;
    static final ColorStateList INK = statusInk(0xFFE7EFF8);

    private TopBarStyle() {}

    static ColorStateList statusInk(int idle) {
        return new ColorStateList(
                new int[][]{{android.R.attr.state_focused}, {}},
                new int[]{FOCUSED_INK, idle});
    }

    static void layout(TextView button, boolean minimal, boolean appLogo) {
        float density = button.getResources().getDisplayMetrics().density;
        int size = Math.round((minimal ? 32 : 42) * density);
        boolean labelled = button.length() > 0;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) button.getLayoutParams();
        lp.width = labelled ? ViewGroup.LayoutParams.WRAP_CONTENT : size;
        lp.height = size;
        lp.setMarginStart(Math.round((minimal ? 6 : 10) * density));
        button.setLayoutParams(lp);
        int inset = minimal ? 7 : 10;
        button.setPaddingRelative(Math.round((labelled ? 16 : inset) * density), 0,
                Math.round((labelled ? 20 : inset) * density), 0);
        button.setCompoundDrawablePadding(labelled ? Math.round(9 * density) : 0);
        sizeIcon(button, minimal, appLogo);
    }

    static void sizeIcon(TextView button, boolean minimal, boolean appLogo) {
        Drawable[] drawables = button.getCompoundDrawablesRelative();
        Drawable icon = drawables[0];
        if (icon == null) return;
        float density = button.getResources().getDisplayMetrics().density;
        int size = Math.round((minimal ? 18 : 22) * density);
        int width = minimal || appLogo ? size : icon.getIntrinsicWidth();
        int height = minimal || appLogo ? size : icon.getIntrinsicHeight();
        if (width <= 0 || height <= 0) return;
        icon.setBounds(0, 0, width, height);
        button.setCompoundDrawablesRelative(icon, drawables[1], drawables[2], drawables[3]);
    }
}
