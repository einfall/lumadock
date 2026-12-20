package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** A small sleigh team drawn in the same units as the winter village. */
final class ChristmasSleigh {
    private static final float TEAM_WIDTH = 130f;
    private static final float SPEED = 33f;
    private static final int SHADOW = 0xFF482636;
    private static final int RED = 0xFFD9444C;
    private static final int GOLD = 0xFFFFCD7D;
    private static final int SNOW = 0xFFF4FAFF;
    private static final int FUR = 0xFFB87953;
    private static final int ANTLER = 0xFF674837;
    private static final double STEP = 2 * Math.PI / 620;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    ChristmasSleigh() {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
    }

    void draw(Canvas canvas, float left, float right, float ground, float scale, long elapsedMs) {
        float track = (right - left) / scale;
        // Wrap only once the runners and both reindeer have passed the snow band's clip edge.
        float distance = (float) ((track * .18f + TEAM_WIDTH + elapsedMs * SPEED / 1000.0)
                % (track + TEAM_WIDTH)) - TEAM_WIDTH;
        float stride = (float) Math.sin(elapsedMs * STEP);
        float secondStride = (float) Math.sin(elapsedMs * STEP + Math.PI * .65);

        int save = canvas.save();
        canvas.translate(left + distance * scale, ground - scale * 1.4f);
        canvas.scale(scale, scale);
        harness(canvas);
        int sleighSave = canvas.save();
        canvas.translate(0, -.45f + stride * .45f);
        sleigh(canvas);
        canvas.restoreToCount(sleighSave);
        reindeer(canvas, 55f, secondStride, false);
        reindeer(canvas, 95f, stride, true);
        canvas.restoreToCount(save);
    }

    private void harness(Canvas canvas) {
        path.rewind();
        path.moveTo(31f, -16f);
        path.quadTo(50f, -9f, 75f, -14f);
        path.quadTo(93f, -10f, 115f, -14f);
        outline(canvas, SHADOW, 1.6f);
        outline(canvas, GOLD, .65f);
    }

    private void sleigh(Canvas canvas) {
        // Sack, coat, beard, and cap behind the side of the sleigh.
        oval(canvas, 5f, -22f, 17f, -9f, 0xFFB99051);
        line(canvas, 8f, -20f, 14f, -20f, GOLD, 1.1f);
        oval(canvas, 15f, -23f, 31f, -9f, RED);
        oval(canvas, 22f, -28f, 30f, -20f, 0xFFF0B794);
        oval(canvas, 25f, -25f, 31f, -19f, SNOW);
        line(canvas, 24f, -20f, 32f, -16f, RED, 4f);
        line(canvas, 31f, -17f, 32f, -16f, SNOW, 2.4f);
        path.rewind();
        path.moveTo(19f, -28f);
        path.quadTo(21f, -36f, 26f, -32f);
        path.lineTo(30f, -27f);
        path.close();
        color(canvas, RED);
        line(canvas, 20f, -28f, 30f, -27f, SNOW, 2f);
        circle(canvas, 19.5f, -29f, 1.6f, SNOW);
        circle(canvas, 28.5f, -25.6f, .55f, SHADOW);

        // Curved body, gold trim and two braces above the runner.
        line(canvas, 12f, -6.5f, 11f, -1.7f, GOLD, 1.6f);
        line(canvas, 32f, -6.5f, 34f, -1.7f, GOLD, 1.6f);
        path.rewind();
        path.moveTo(3f, -14f);
        path.quadTo(9f, -11f, 16f, -12f);
        path.lineTo(31f, -12f);
        path.quadTo(38f, -12f, 43f, -17f);
        path.quadTo(44f, -8f, 36f, -5f);
        path.lineTo(12f, -5f);
        path.quadTo(6f, -5f, 3f, -14f);
        path.close();
        color(canvas, 0xFFB92F42);
        outline(canvas, SHADOW, 1.3f);
        path.rewind();
        path.moveTo(5f, -12.7f);
        path.quadTo(11f, -10f, 18f, -10.7f);
        path.lineTo(33f, -10.7f);
        path.quadTo(38f, -10.7f, 42f, -15.2f);
        outline(canvas, GOLD, 1.1f);
        path.rewind();
        path.moveTo(2f, -3f);
        path.quadTo(3f, -.9f, 8f, -.9f);
        path.lineTo(38f, -.9f);
        path.quadTo(46f, -.9f, 48f, -6.3f);
        outline(canvas, SHADOW, 2.7f);
        outline(canvas, GOLD, 1.5f);
    }

    private void reindeer(Canvas canvas, float x, float stride, boolean leader) {
        int save = canvas.save();
        canvas.translate(x, -.75f * Math.abs(stride));
        leg(canvas, 9.5f, -stride, 0xFF845138);
        leg(canvas, 20f, stride, 0xFF845138);
        leg(canvas, 8f, stride, FUR);
        leg(canvas, 22f, -stride, FUR);
        line(canvas, 6f, -14f, 2f, -17f, ANTLER, 1.8f);
        oval(canvas, 5f, -18f, 25f, -9f, FUR);
        line(canvas, 20f, -13.5f, 24f, -21f, FUR, 5.2f);
        oval(canvas, 21f, -23f, 32f, -17f, FUR);
        oval(canvas, 26f, -20f, 32.7f, -16.8f, 0xFFD99F73);
        line(canvas, 22.5f, -19.2f, 26f, -17.3f, RED, 1.7f);
        circle(canvas, 24f, -16.8f, 1.15f, GOLD);
        circle(canvas, 27.1f, -21f, .66f, SHADOW);
        circle(canvas, 32.3f, -18.5f, leader ? 1.4f : 1f, leader ? 0xFFF2545B : SHADOW);
        path.rewind();
        path.moveTo(25f, -22.5f);
        path.lineTo(24f, -27f);
        path.lineTo(24.6f, -31f);
        path.moveTo(24f, -26.8f);
        path.lineTo(20.8f, -27.7f);
        path.lineTo(19.5f, -30.4f);
        path.moveTo(27f, -23f);
        path.lineTo(28.6f, -27f);
        path.lineTo(28.4f, -30.3f);
        path.moveTo(28.6f, -27f);
        path.lineTo(31f, -28.4f);
        outline(canvas, ANTLER, 1.15f);
        canvas.restoreToCount(save);
    }

    private void leg(Canvas canvas, float x, float stride, int tint) {
        path.rewind();
        path.moveTo(x, -11.5f);
        path.lineTo(x + 2.1f * stride, -6f);
        float endX = x + 5.3f * stride;
        float endY = -1.3f - Math.max(0, stride) * 2.9f;
        path.lineTo(endX, endY);
        outline(canvas, tint, 1.9f);
        line(canvas, endX, endY, endX + 1.2f, endY, ANTLER, 1.5f);
    }

    private void oval(Canvas canvas, float left, float top, float right, float bottom, int tint) {
        fill.setColor(tint);
        canvas.drawOval(left, top, right, bottom, fill);
    }

    private void circle(Canvas canvas, float x, float y, float radius, int tint) {
        fill.setColor(tint);
        canvas.drawCircle(x, y, radius, fill);
    }

    private void line(Canvas canvas, float x, float y, float endX, float endY, int tint, float width) {
        stroke.setColor(tint);
        stroke.setStrokeWidth(width);
        canvas.drawLine(x, y, endX, endY, stroke);
    }

    private void color(Canvas canvas, int tint) {
        fill.setColor(tint);
        canvas.drawPath(path, fill);
    }

    private void outline(Canvas canvas, int tint, float width) {
        stroke.setColor(tint);
        stroke.setStrokeWidth(width);
        canvas.drawPath(path, stroke);
    }
}
