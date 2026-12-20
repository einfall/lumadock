package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Draws the tvOS style lighter band behind the first (dock) row and adds a gap below it. */
public class DockDecoration extends RecyclerView.ItemDecoration {

    private final int dockSize;
    private final float density;
    private final RectF rect = new RectF();
    private final DockSurface surface;
    private ChristmasDockTrim christmas;
    private boolean animateChristmas;
    private long christmasStartedAt;
    private long nextChristmasFrameAt;
    private DockStyle custom;
    private float pageRoom;
    private boolean boundsValid;
    private float radius;
    DockDecoration withPageRoom(float room){pageRoom=Math.max(0,room);return this;}
    DockDecoration withChristmas(boolean enabled, boolean animate) {
        christmas = enabled ? new ChristmasDockTrim(density) : null;
        animateChristmas = animate;
        christmasStartedAt = SystemClock.uptimeMillis();
        return this;
    }
    boolean bounds(RectF out){out.set(rect);return boundsValid;}
    boolean bounds(RecyclerView parent,RectF out){boolean valid=measureBounds(parent);out.set(rect);return valid;}
    DockDecoration(int size,float density,boolean translucent,boolean names,int opacity,boolean lightGlass,boolean evenPadding,boolean visible,boolean singleRow,boolean bandAll,DockStyle style){this(size,density,translucent,names,opacity,lightGlass,evenPadding,visible,singleRow,bandAll);setStyle(style);}
    void setStyle(DockStyle style) { custom = style; surface.setStyle(style); }


    /** Extra band below the tiles for their names (always_show_names), in px. */
    private final float namesRoom;
    private final boolean evenPadding;
    /** Draw the band and its edge (config.xml dock_band); false leaves the tiles floating on the wallpaper. */
    private final boolean bandVisible;
    /** single_row: the tiles after the dock share its row, so they take the same offsets to stay level with it. */
    private final boolean singleRow;
    /** dock_band_all: in a single row, the band runs behind every app instead of the dock apps only. */
    private final boolean bandAll;

    /**
     * @param translucent the cinematic shelf's band: the artwork and the glow show through it.
     * @param names       the dock tiles show their names, so the band reaches down over them.
     * @param opacity     the plain band's opacity in percent (dock_opacity), so a wallpaper can show through it.
     * @param lightGlass  a light frosted band like the pills, for a sky or wallpaper behind it.
     * @param evenPadding the band's padding is the gap between the tiles on all four sides (dock_even_padding).
     * @param bandVisible false skips the band and its edge, so the tiles float on the wallpaper (dock_band).
     * @param singleRow   every app sits in the dock's row (single_row); the band covers the dock apps only, unless bandAll.
     * @param bandAll     with singleRow, the band runs behind every app in the row (dock_band_all).
     */
    DockDecoration(int dockSize, float density, boolean translucent, boolean names, int opacity, boolean lightGlass,
                   boolean evenPadding, boolean bandVisible, boolean singleRow, boolean bandAll) {
        this.dockSize = dockSize;
        this.singleRow = singleRow;
        this.bandAll = singleRow && bandAll;
        this.density = density;
        this.namesRoom = names ? 22 * density : 0;

        this.evenPadding = evenPadding;
        this.bandVisible = bandVisible;
        surface = new DockSurface(density, translucent, opacity, lightGlass);
    }

    /** Concentric corners: the band's radius is the tiles' radius plus the band's padding around them. */
    static float radiusPx(float tileRadiusPx, float paddingPx) {
        return tileRadiusPx + paddingPx;
    }

    /**
     * The band's padding on every side for dock_even_padding: the gap between two dock tiles (a cell minus its tile, as
     * AppAdapter.tileWidthPx lays them out), capped by the room the grid leaves at its edges.
     */
    static float evenPaddingPx(int innerWidthPx, int columns, int tileWidthPx, float roomPx) {
        float gap = columns > 0 ? innerWidthPx / (float) columns - tileWidthPx : 0f;
        return Math.max(0f, Math.min(gap, roomPx));
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {
        int pos = parent.getChildAdapterPosition(view);
        if (pos >= 0 && (singleRow || pos < dockSize)) {
            outRect.top = (int) (6 * density);
            outRect.bottom = (int) (12 * density);
        }
    }

    private boolean measureBounds(RecyclerView parent) {
        boundsValid=false;
        boolean any = false;
        int cardWidth = 0, cardHeight = 0;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            int pos = parent.getChildAdapterPosition(child);
            if (pos < 0 || (!bandAll && pos >= dockSize)) continue;
            RecyclerView.ViewHolder vh = parent.getChildViewHolder(child);
            View card = vh instanceof AppAdapter.Holder ? ((AppAdapter.Holder) vh).card : child.findViewById(R.id.card);
            if (card == null) continue;
            float l = child.getLeft() + card.getLeft();
            float t = child.getTop() + card.getTop() + child.getTranslationY();
            float r = l + card.getWidth();
            float b = t + card.getHeight();
            cardWidth = card.getWidth();
            cardHeight = card.getHeight();
            if (!any) {
                rect.set(l, t, r, b);
                any = true;
            } else {
                rect.union(l, t, r, b);
            }
        }
        if (!any) return false;
        float pad = 14 * density;
        // The band can only draw inside the grid, and the first and last dock tiles sit 12dp in from its
        // edges: a full 14dp at the sides sliced the rounded ends flat (#454). Keep the sides, with the
        // 1dp edge line, inside the grid; the top and bottom have room.
        // 22dp at the sides (the grid's 10dp padding makes room): a focused first or last tile grows about 7dp
        // outwards and still keeps about the band's top margin from its rounded end.
        float sidePad = 22 * density;
        float side = Math.max(0f, Math.min(sidePad, Math.min(rect.left, parent.getWidth() - rect.right) - density));
        radius = AppAdapter.cornerRadius(parent.getContext(), cardWidth, cardHeight, density);
        if (evenPadding) {
            // The same padding on all four sides, so the band's corners are concentric with the tiles' everywhere.
            int inner = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
            // A single row's tiles can run off the screen, so only its top limits the padding; its ends are clamped below.
            float room = (singleRow ? rect.top : Math.min(rect.top, Math.min(rect.left, parent.getWidth() - rect.right))) - density;
            float even = evenPaddingPx(inner, dockSize, cardWidth, room);
            rect.inset(-even, -even);
            radius = radiusPx(radius, even);
        } else {
            // dock_even_padding off: the band as before, with its fixed 26 dp corners.
            rect.inset(singleRow ? -sidePad : -side, -pad);
            radius = 26 * density;
        }
        if (singleRow) {
            // Tiles past the screen's edge: the band stops at the grid's edge with its rounded end instead of being
            // sliced square there.
            rect.left = bandAll ? density : Math.max(rect.left, density);
            rect.right = bandAll ? parent.getWidth()-density : Math.min(rect.right, parent.getWidth() - density);
        }
        rect.bottom += namesRoom+pageRoom;
        boundsValid=true;
        return true;
    }
    @Override
    public void onDraw(@NonNull Canvas c,@NonNull RecyclerView parent,@NonNull RecyclerView.State state){
        if(!measureBounds(parent))return;
        if (custom == null ? bandVisible : custom.visible) surface.draw(c, rect, radius, true);
        if (christmas != null) {
            long now = SystemClock.uptimeMillis();
            long elapsed = animateChristmas ? now - christmasStartedAt : 0L;
            boolean drewSleigh = christmas.draw(c, rect, elapsed);
            if (drewSleigh && animateChristmas && now >= nextChristmasFrameAt && parent.isShown()
                    && parent.getWindowVisibility() == View.VISIBLE) {
                nextChristmasFrameAt = now + 33L;
                parent.postInvalidateDelayed(33L);
            }
        }
    }
}
