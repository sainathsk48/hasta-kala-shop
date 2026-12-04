package com.hastakala.ledger;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/** Calendar boundaries shared by the database query and the chart buckets. */
final class SalesPeriod {
    private static final Locale ENGLISH = Locale.ENGLISH;
    private final LocalDate start;
    private final LocalDate end;
    private final ZoneId zone;
    private final boolean monthly;

    SalesPeriod(LocalDate today, ZoneId zone, boolean monthly) {
        this.zone = zone;
        this.monthly = monthly;
        this.start = monthly ? today.withDayOfMonth(1)
                : today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        this.end = monthly ? start.plusMonths(1) : start.plusWeeks(1);
    }

    long startMillis() {
        return start.atStartOfDay(zone).toInstant().toEpochMilli();
    }

    long endMillis() {
        return end.atStartOfDay(zone).toInstant().toEpochMilli();
    }

    String label() {
        if (monthly) {
            return format(start, "MMMM yyyy");
        }
        LocalDate lastDay = end.minusDays(1);
        String firstPattern = start.getYear() != lastDay.getYear() ? "d MMM yyyy"
                : start.getMonth() != lastDay.getMonth() ? "d MMM" : "d";
        return format(start, firstPattern) + " – " + format(lastDay, "d MMM yyyy");
    }

    int bucketCount() {
        return monthly ? (start.lengthOfMonth() + 6) / 7 : 7;
    }

    int bucketAt(long timestamp) {
        LocalDate date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate();
        if (date.isBefore(start) || !date.isBefore(end)) {
            throw new IllegalArgumentException("Sale falls outside the report dates");
        }
        int day = (int) ChronoUnit.DAYS.between(start, date);
        return monthly ? day / 7 : day;
    }

    String bucketLabel(int index) {
        if (!monthly) {
            return format(start.plusDays(index), "EEE");
        }
        int firstDay = 1 + index * 7;
        int lastDay = Math.min(firstDay + 6, start.lengthOfMonth());
        return firstDay == lastDay ? String.valueOf(firstDay) : firstDay + "–" + lastDay;
    }

    private String format(LocalDate date, String pattern) {
        return date.format(DateTimeFormatter.ofPattern(pattern, ENGLISH));
    }
}
