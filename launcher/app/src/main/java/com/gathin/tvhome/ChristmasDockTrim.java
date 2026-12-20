package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** A small winter village fitted to the upper edge of the dock. */
final class ChristmasDockTrim {
    static final String ENABLED = "dock_christmas_trim";

    private static final int SNOW = 0xFFF4FAFF;
    private static final int SNOW_SHADE = 0xFFC9DFEE;
    private static final int PINE_DARK = 0xFF173B40;
    private static final int PINE_LIGHT = 0xFF2D615E;
    private static final int WINDOW = 0xFFFFCF79;

    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ChristmasSleigh sleigh = new ChristmasSleigh();

    ChristmasDockTrim(float density) {
        this.density = density;
    }

    boolean draw(Canvas canvas, RectF dock, long elapsedMs) {
        if (dock.isEmpty() || dock.top < 0f || density <= 0f) return false;
        float margin = Math.min(16f * density, dock.width() * .06f);
        float left = dock.left + margin;
        float right = dock.right - margin;
        float ground = dock.top;
        float scale = Math.min(density, Math.min((right - left) / 170f, ground / 37f));

        int saved = canvas.save();
        canvas.clipRect(left, Math.max(0, ground - 37f * density), right, ground + 4f * density);
        boolean hasRoom = scale >= .3f * density;
        if (hasRoom) {
            int scene = canvas.save();
            canvas.translate(dock.centerX(), ground);
            canvas.scale(scale, scale);
            tree(canvas, -72f, 20f);
            tree(canvas, -55f, 26f);
            tree(canvas, 62f, 24f);
            tree(canvas, 74f, 17f);
            cabin(canvas, -29f, 21f, 21f, 0xFF796359);
            cabin(canvas, 3f, 32f, 31f, 0xFF995B49);
            snowman(canvas, 36f);
            present(canvas, 47f, 0f, 9f, 7f, 0xFFA4474C, 0xFFF0C874);
            present(canvas, 54f, 0f, 6f, 5f, 0xFF397783, 0xFFE9E9CE);
            canvas.restoreToCount(scene);
        }
        ridge(canvas, left, right, ground);
        if (hasRoom) sleigh.draw(canvas, left, right, ground, scale, elapsedMs);
        canvas.restoreToCount(saved);
        return hasRoom;
    }

    private void ridge(Canvas canvas, float left, float right, float ground) {
        float width = right - left;
        float d = density;
        path.rewind();
        path.moveTo(left, ground + d);
        path.cubicTo(left + width * .04f, ground - 2f * d,
                left + width * .12f, ground - 1.4f * d, left + width * .20f, ground - .5f * d);
        path.cubicTo(left + width * .30f, ground + 1.4f * d,
                left + width * .36f, ground - 2.4f * d, left + width * .48f, ground - 1.6f * d);
        path.cubicTo(left + width * .59f, ground - .5f * d,
                left + width * .68f, ground - 2f * d, left + width * .79f, ground - .3f * d);
        path.cubicTo(left + width * .89f, ground + d,
                right - width * .04f, ground - 1.3f * d, right, ground + d);
        path.cubicTo(right - width * .04f, ground + 3f * d,
                left + width * .10f, ground + 3.4f * d, left, ground + d);
        path.close();
        fill(canvas, SNOW_SHADE);
        int top = canvas.save();
        canvas.clipRect(left, ground - 4f * d, right, ground + .8f * d);
        fill(canvas, SNOW);
        canvas.restoreToCount(top);
    }

    private void tree(Canvas canvas, float x, float height) {
        box(canvas, x - 1f, -4f, x + 1f, 0f, 0xFF5C4E46);
        float width = height * .38f;
        triangle(canvas, x, -height * .72f, x - width, -2f, x + width, -2f, PINE_DARK);
        triangle(canvas, x, -height * .88f, x - width * .82f, -height * .30f,
                x + width * .82f, -height * .30f, PINE_LIGHT);
        triangle(canvas, x, -height, x - width * .60f, -height * .52f,
                x + width * .60f, -height * .52f, PINE_DARK);
        triangle(canvas, x, -height, x - width * .39f, -height * .68f,
                x + width * .32f, -height * .73f, SNOW);
        triangle(canvas, x - .8f, -height * .55f, x - width * .73f, -height * .30f,
                x + width * .22f, -height * .39f, SNOW_SHADE);
        triangle(canvas, x + .5f, -height * .32f, x - width * .78f, -4f,
                x + width * .85f, -4.7f, SNOW);
    }

    private void cabin(Canvas canvas, float x, float width, float height, int wall) {
        float half = width * .5f;
        float eave = -height * .55f;
        box(canvas, x - half * .83f, eave, x + half * .83f, 0f, wall);
        box(canvas, x - half * .83f, -2.6f, x + half * .83f, 0f, 0xFF60514E);
        box(canvas, x + half * .35f, -height * .91f, x + half * .60f, eave, 0xFF6D4642);
        box(canvas, x + half * .31f, -height * .94f, x + half * .65f, -height * .87f, SNOW);
        triangle(canvas, x, -height, x - half, eave + 1.6f, x + half, eave + 1.6f, 0xFF573744);
        path.rewind();
        path.moveTo(x, -height - .7f);
        path.lineTo(x + half + 1.5f, eave + .4f);
        path.quadTo(x + half * .72f, eave + 1.7f, x + half * .50f, eave - .8f);
        path.lineTo(x, -height + 3.7f);
        path.lineTo(x - half + .8f, eave + 1.6f);
        path.quadTo(x - half - 2f, eave + 1f, x - half - 1.5f, eave + .1f);
        path.close();
        fill(canvas, SNOW);
        float windowHalf = width * .10f;
        float windowY = eave + 3.4f;
        window(canvas, x - half * .50f, windowY, windowHalf);
        window(canvas, x + half * .50f, windowY, windowHalf);
        box(canvas, x - width * .075f, -height * .29f, x + width * .075f, 0f, 0xFF513B38);
        paint.setColor(WINDOW);
        canvas.drawCircle(x + width * .045f, -height * .13f, .65f, paint);
    }

    private void window(Canvas canvas, float x, float top, float half) {
        box(canvas, x - half - .65f, top - .75f, x + half + .65f, top + half * 2f + .8f, 0x995F372B);
        box(canvas, x - half, top, x + half, top + half * 2f, WINDOW);
        box(canvas, x - .32f, top, x + .32f, top + half * 2f, 0xFFB36B3E);
        box(canvas, x - half, top + half - .32f, x + half, top + half + .32f, 0xFFB36B3E);
    }

    private void snowman(Canvas canvas, float x) {
        paint.setColor(SNOW_SHADE);
        canvas.drawCircle(x, -4.5f, 4.7f, paint);
        paint.setColor(SNOW);
        canvas.drawCircle(x - .5f, -5f, 4.1f, paint);
        canvas.drawCircle(x - .4f, -11.2f, 3.4f, paint);
        box(canvas, x - 4.1f, -14.5f, x + 3.6f, -13.1f, 0xFF2E3948);
        box(canvas, x - 2.8f, -17.2f, x + 2.35f, -14.1f, 0xFF2E3948);
        box(canvas, x - 3.55f, -9.2f, x + 3.4f, -7.7f, 0xFFAD4D53);
        box(canvas, x + 1.7f, -8.1f, x + 3.1f, -5.3f, 0xFFAD4D53);
        triangle(canvas, x + .6f, -11.6f, x + 3.7f, -10.8f, x + .6f, -10.1f, 0xFFDA813C);
        paint.setColor(0xFF394852);
        canvas.drawCircle(x - 1.5f, -12.1f, .5f, paint);
        canvas.drawCircle(x + .35f, -12.3f, .5f, paint);
        canvas.drawCircle(x - .35f, -5.9f, .62f, paint);
    }

    private void present(Canvas canvas, float x, float y, float width, float height, int color, int ribbon) {
        box(canvas, x, y - height, x + width, y, color);
        box(canvas, x + width * .43f, y - height, x + width * .57f, y, ribbon);
        box(canvas, x, y - height * .68f, x + width, y - height * .50f, ribbon);
        triangle(canvas, x + width * .50f, y - height, x + width * .20f, y - height - 2f,
                x + width * .20f, y - height, ribbon);
        triangle(canvas, x + width * .50f, y - height, x + width * .80f, y - height - 2f,
                x + width * .80f, y - height, ribbon);
    }

    private void box(Canvas canvas, float left, float top, float right, float bottom, int color) {
        paint.setColor(color);
        canvas.drawRect(left, top, right, bottom, paint);
    }

    private void triangle(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        path.rewind();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        fill(canvas, color);
    }

    private void fill(Canvas canvas, int color) {
        paint.setColor(color);
        canvas.drawPath(path, paint);
    }
}
