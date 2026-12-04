package com.hastakala.ledger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

public class SalesPeriodTest {
    private static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");

    @Test public void weekCrossesYearAndIncludesSundayEvening() {
        SalesPeriod week = new SalesPeriod(LocalDate.of(2026, 1, 1), KOLKATA, false);
        assertEquals(midnight(2025, 12, 29), week.startMillis());
        assertEquals(midnight(2026, 1, 5), week.endMillis());
        assertEquals("29 Dec 2025 – 4 Jan 2026", week.label());
        assertEquals(0, week.bucketAt(week.startMillis()));
        assertEquals(6, week.bucketAt(week.endMillis() - 1));
        assertThrows(IllegalArgumentException.class, () -> week.bucketAt(week.endMillis()));
        assertThrows(IllegalArgumentException.class, () -> week.bucketAt(week.startMillis() - 1));
    }

    @Test public void leapDayUsesPartialFinalBucket() {
        SalesPeriod month = new SalesPeriod(LocalDate.of(2024, 2, 8), KOLKATA, true);
        assertEquals(5, month.bucketCount());
        assertEquals("February 2024", month.label());
        assertEquals("1–7", month.bucketLabel(0));
        assertEquals("29", month.bucketLabel(4));
        assertEquals(4, month.bucketAt(midnight(2024, 2, 29)));
        assertEquals(midnight(2024, 3, 1), month.endMillis());
    }

    @Test public void shortMonthHasFourBuckets() {
        SalesPeriod month = new SalesPeriod(LocalDate.of(2026, 2, 28), KOLKATA, true);
        assertEquals(4, month.bucketCount());
        assertEquals("22–28", month.bucketLabel(3));
    }

    @Test public void localMidnightDrivesWeekAcrossDaylightSavingChange() {
        ZoneId newYork = ZoneId.of("America/New_York");
        SalesPeriod week = new SalesPeriod(LocalDate.of(2026, 3, 8), newYork, false);
        assertEquals(Duration.ofHours(167).toMillis(), week.endMillis() - week.startMillis());
        assertEquals(6, week.bucketAt(week.endMillis() - 1));
        assertEquals("Sun", week.bucketLabel(6));
    }

    private static long midnight(int year, int month, int day) {
        return LocalDate.of(year, month, day).atStartOfDay(KOLKATA).toInstant().toEpochMilli();
    }
}
