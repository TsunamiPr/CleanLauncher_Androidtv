package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The wallpaper slideshow interval, the dock offset range and the Vietnamese (UTC+7) lunar dates the settings rely on. */
public class SlideshowAndLunarTest {
    @Test public void intervalFallsBackToTenMinutesAndStopsAtADay() {
        assertEquals(10, WallpaperRotation.clampInterval(0));
        assertEquals(10, WallpaperRotation.clampInterval(-5));
        assertEquals(1, WallpaperRotation.clampInterval(1));
        assertEquals(180, WallpaperRotation.clampInterval(180));
        assertEquals(1440, WallpaperRotation.clampInterval(99999));
    }

    @Test public void everyOfferedIntervalIsValidAndAscending() {
        int last = 0;
        for (int minutes : WallpaperRotation.INTERVAL_CHOICES) {
            assertEquals(minutes, WallpaperRotation.clampInterval(minutes));
            assertTrue(minutes > last);
            last = minutes;
        }
    }

    @Test public void dockOffsetRangeIsSymmetric() {
        assertEquals(-Config.DOCK_OFFSET_MIN, Config.DOCK_OFFSET_MAX);
    }

    @Test public void vietnameseNewYearDays() {
        assertArrayEquals(new int[]{1, 1, 2024, 0}, Lunar.fromSolar(10, 2, 2024, 7));
        assertArrayEquals(new int[]{1, 1, 2025, 0}, Lunar.fromSolar(29, 1, 2025, 7));
        assertArrayEquals(new int[]{1, 1, 2026, 0}, Lunar.fromSolar(17, 2, 2026, 7));
    }

    @Test public void midAutumnAndNewYearsDay() {
        // Rằm tháng 8 năm 2025 (6 October 2025) and 1 January 2026 (13th of the 11th month).
        assertArrayEquals(new int[]{15, 8, 2025, 0}, Lunar.fromSolar(6, 10, 2025, 7));
        assertArrayEquals(new int[]{13, 11, 2025, 0}, Lunar.fromSolar(1, 1, 2026, 7));
    }
}
