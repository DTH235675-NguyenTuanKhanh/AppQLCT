package com.example.qlct;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

final class TransactionDates {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final Pattern STORAGE_FORMAT = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    private TransactionDates() { }

    static String today() {
        return inZone(System.currentTimeMillis(), TimeZone.getDefault());
    }

    static String inZone(long milliseconds, TimeZone zone) {
        GregorianCalendar calendar = newCalendar(zone);
        calendar.setTimeInMillis(milliseconds);
        return storageDate(calendar);
    }

    static long toPickerSelection(String date) {
        GregorianCalendar calendar = parse(date);
        if (calendar == null) {
            throw new IllegalArgumentException("Invalid transaction date");
        }
        return calendar.getTimeInMillis();
    }

    static String fromPickerSelection(long milliseconds) {
        return inZone(milliseconds, UTC);
    }

    static String validDate(String date) {
        return parse(date) == null ? null : date;
    }

    static String display(String date) {
        GregorianCalendar calendar = parse(date);
        if (calendar == null) {
            return null;
        }
        return String.format(Locale.ROOT, "%02d/%02d/%04d", calendar.get(Calendar.DAY_OF_MONTH),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.YEAR));
    }

    static String monthStart(String date) {
        return date.substring(0, 7) + "-01";
    }

    static String offsetMonth(String monthStart, int months) {
        GregorianCalendar calendar = parse(monthStart);
        if (calendar == null) {
            throw new IllegalArgumentException("Invalid report month");
        }
        calendar.add(Calendar.MONTH, months);
        return storageDate(calendar);
    }

    static String nextOccurrence(String current, int anchorDay) {
        GregorianCalendar calendar = parse(monthStart(current));
        if (calendar == null || anchorDay < 1 || anchorDay > 31) {
            throw new IllegalArgumentException("Invalid recurrence");
        }
        calendar.add(Calendar.MONTH, 1);
        calendar.set(Calendar.DAY_OF_MONTH, Math.min(anchorDay, calendar.getActualMaximum(Calendar.DAY_OF_MONTH)));
        return storageDate(calendar);
    }

    private static GregorianCalendar parse(String date) {
        if (date == null || !STORAGE_FORMAT.matcher(date).matches()) {
            return null;
        }
        GregorianCalendar calendar = newCalendar(UTC);
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(Integer.parseInt(date.substring(0, 4)), Integer.parseInt(date.substring(5, 7)) - 1,
                Integer.parseInt(date.substring(8, 10)));
        try {
            calendar.getTimeInMillis();
            return calendar;
        } catch (IllegalArgumentException invalidDate) {
            return null;
        }
    }

    private static GregorianCalendar newCalendar(TimeZone zone) {
        GregorianCalendar calendar = new GregorianCalendar(zone, Locale.ROOT);
        calendar.setGregorianChange(new Date(Long.MIN_VALUE));
        return calendar;
    }

    private static String storageDate(Calendar calendar) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
    }
}
