package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.*;

public class TileLayoutPolicyTest {
    @Test public void unsupportedShapesRetainBanners() {
        assertEquals("banner", TileLayoutPolicy.shape(null));
        assertEquals("banner", TileLayoutPolicy.shape("unknown"));
        assertEquals("square", TileLayoutPolicy.shape("square"));
        assertEquals("circle", TileLayoutPolicy.shape("circle"));
    }

    @Test public void importedValuesStayInsideSupportedLimits() {
        assertEquals(50, TileLayoutPolicy.size(-10));
        assertEquals(125, TileLayoutPolicy.size(900));
        assertEquals(0, TileLayoutPolicy.corner(-1));
        assertEquals(60, TileLayoutPolicy.corner(900));
        assertEquals(0, TileLayoutPolicy.spacing(-10));
        assertEquals(48, TileLayoutPolicy.spacing(900));
    }

    @Test public void bannerHeightRetainsOriginalGeometry() {
        for (int width = 1; width <= 800; width++) {
            assertEquals(AppAdapter.tileHeightPx(width), TileLayoutPolicy.height(width, "banner"));
        }
    }

    @Test public void squareAndCircleUseEqualSides() {
        for (int width : new int[]{80, 120, 180, 277, 360}) {
            assertEquals(width, TileLayoutPolicy.height(width, "square"));
            assertEquals(width, TileLayoutPolicy.height(width, "circle"));
        }
    }

    @Test public void unchangedSizeAndSpacingPreserveEveryLegacyColumnWidth() {
        for (float density : new float[]{1, 1.5f, 2}) {
            for (int columns = 4; columns <= 8; columns++) {
                int inner = Math.round(848 * density);
                int original = AppAdapter.tileWidthPx(inner, columns, density);
                assertEquals(original, TileLayoutPolicy.width(original, inner, columns, density, 100, 16));
            }
        }
    }

    @Test public void smallerTilesReallyShrinkBelowTheOldEightyDpFloor() {
        int original = AppAdapter.tileWidthPx(1696, 7, 2);
        int smaller = TileLayoutPolicy.width(original, 1696, 7, 2, 50, 16);
        assertEquals(Math.round(original / 2f), smaller);
        assertTrue(smaller < 80 * 2);
    }

    @Test public void largerTilesRespectCellRoomForTheFocusZoom() {
        for (int columns = 4; columns <= 8; columns++) {
            int original = AppAdapter.tileWidthPx(1696, columns, 2);
            int width = TileLayoutPolicy.width(original, 1696, columns, 2, 125, 16);
            assertTrue(width * AppAdapter.FOCUS_SCALE + 24 <= 1696 / columns + 1);
        }
    }

    @Test public void increasingSpacingCannotEnlargeTheArtwork() {
        int original = AppAdapter.tileWidthPx(1696, 4, 2);
        int previous = Integer.MAX_VALUE;
        for (int gap = 0; gap <= 48; gap++) {
            int width = TileLayoutPolicy.width(original, 1696, 4, 2, 125, gap);
            assertTrue(width <= previous);
            previous = width;
        }
    }

    @Test public void compactShapesStartAtSeventyPercentBeforeTheUserScale() {
        int legacy = AppAdapter.tileWidthPx(1696, 8, 2);
        for (String shape : new String[]{"square", "circle"}) {
            assertEquals(Math.round(legacy * .70f),
                    TileLayoutPolicy.width(legacy, 1696, 8, 2, 100, 16, shape));
            assertEquals(Math.round(legacy * .70f * .50f),
                    TileLayoutPolicy.width(legacy, 1696, 8, 2, 50, 16, shape));
        }
    }

    @Test public void horizontalSpacingChangesTheGapWithoutChangingUnconstrainedIcons() {
        for (int columns : new int[]{4, 5, 8}) {
            int legacy = AppAdapter.tileWidthPx(1696, columns, 2);
            int natural = Math.round(legacy * .70f);
            int previousGap = -1;
            for (int spacing : new int[]{0, 16, 48}) {
                int artwork = TileLayoutPolicy.width(legacy, 1696, columns, 2, 100, spacing, "square");
                assertEquals("Icon size is independent when the row fits", natural, artwork);
                int pitch = TileLayoutPolicy.pitch(artwork, legacy, 1696, columns, spacing);
                int visibleGap = pitch - artwork;
                assertTrue("Actual neighboring icon edges must move apart", visibleGap > previousGap);
                previousGap = visibleGap;
                int inset = TileLayoutPolicy.inset(1696, columns, pitch);
                assertEquals("Paging and pivot retain this exact stride", pitch, (1696 - 2 * inset) / columns);
            }
        }
    }

    @Test public void gridOffsetsCenterTheRowAtTheSameActualPitch() {
        int inner = 1696, columns = 5, pitch = 270, previous = 0;
        for (int column = 0; column < columns; column++) {
            int shift = TileLayoutPolicy.rowShift(column, columns, inner, pitch, false);
            int center = Math.round((column + .5f) * inner / columns) + shift;
            if (column > 0) assertEquals(pitch, center - previous, 1);
            assertEquals(-shift, TileLayoutPolicy.rowShift(column, columns, inner, pitch, true));
            previous = center;
        }
        assertEquals(0, TileLayoutPolicy.rowShift(2, 5, inner, pitch, false));
    }

    @Test public void zeroSpacingReservesTheAdvancedFocusBouncePeak() {
        float target = new FocusMotion(true, true, true, true, true).scale(true, true);
        float tension = 1.4f;
        float overshoot = 4 * tension * tension * tension / (27 * (tension + 1) * (tension + 1));
        float peak = 1 + (target - 1) * (1 + overshoot);
        assertTrue(TileLayoutPolicy.MAX_FOCUS_SCALE >= peak);
        for (int columns = 4; columns <= 8; columns++) {
            int legacy = AppAdapter.tileWidthPx(1696, columns, 2);
            int artwork = TileLayoutPolicy.width(legacy, 1696, columns, 2, 125, 0, "circle");
            int pitch = TileLayoutPolicy.pitch(artwork, legacy, 1696, columns, 0);
            assertTrue("Focus bounce must fit the first and last cell", artwork * peak <= pitch);
        }
    }

    @Test public void eightNarrowColumnsOverrideOnlyTheUnsafeLegacyMinimum() {
        int inner = 960, columns = 8;
        int legacy = AppAdapter.tileWidthPx(inner, columns, 2);
        assertTrue("Demonstrate the old minimum overflow", legacy * TileLayoutPolicy.MAX_FOCUS_SCALE > inner / columns);
        int artwork = TileLayoutPolicy.width(legacy, inner, columns, 2, 100, 16, "banner");
        assertTrue(artwork > 0);
        assertTrue(artwork < legacy);
        assertTrue(artwork * TileLayoutPolicy.MAX_FOCUS_SCALE <= inner / columns);
        int gapAtZero = -1;
        for (int spacing : new int[]{0, 16, 48}) {
            int square = TileLayoutPolicy.width(legacy, inner, columns, 2, 125, spacing, "square");
            int pitch = TileLayoutPolicy.pitch(square, legacy, inner, columns, spacing);
            assertTrue("Every configured cell remains on screen", pitch * columns <= inner);
            if (spacing == 0) gapAtZero = pitch - square;
            if (spacing == 48) assertTrue(pitch - square > gapAtZero);
        }
    }

    @Test public void verticalSpacingRetainsLegacyDefaultsAndNeverBecomesNegative() {
        assertEquals(45, TileLayoutPolicy.extra(true, 16));
        assertEquals(32, TileLayoutPolicy.extra(false, 16));
        for (int gap = -10; gap <= 100; gap++) {
            assertTrue(TileLayoutPolicy.padding(true, gap) >= 0);
            assertTrue(TileLayoutPolicy.padding(false, gap) >= 0);
        }
        assertTrue(TileLayoutPolicy.extra(true, 40) > TileLayoutPolicy.extra(true, 16));
    }

    @Test public void squareRowsFitOrKeepTheSameDeliberateScrollFloor() {
        for (int rows = 1; rows <= 3; rows++) {
            int width = TileLayoutPolicy.fitSquareRows(300, 846, rows, true, true, 2, 16);
            assertTrue(width >= Math.round(300 * .85f));
            assertTrue(width <= 300);
        }
        assertEquals(300, TileLayoutPolicy.fitSquareRows(300, 846, 0, true, true, 2, 16));
        assertEquals(300, TileLayoutPolicy.fitSquareRows(300, 0, 3, true, true, 2, 16));
    }

    @Test public void circleRadiusFollowsItsDiameterInsteadOfTheCornerSetting() {
        assertEquals(90, TileLayoutPolicy.radius("circle", 0, 180, 180, 1), .001f);
        assertEquals(90, TileLayoutPolicy.radius("circle", 60, 180, 180, 1), .001f);
        assertEquals(60, TileLayoutPolicy.radius("circle", 16, 180, 120, 1), .001f);
    }

    @Test public void bannerRadiusDefaultMatchesTheOriginalAtEverySize() {
        for (int width : new int[]{80, 120, 180, 277, 360, 500}) {
            assertEquals(AppAdapter.cornerRadius(width, 2),
                    TileLayoutPolicy.radius("banner", 16, width, AppAdapter.tileHeightPx(width), 2), .001f);
        }
        assertEquals(0, TileLayoutPolicy.radius("square", 0, 180, 180, 1), .001f);
    }
}
