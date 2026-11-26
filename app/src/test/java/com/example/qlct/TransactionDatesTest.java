package com.example.qlct;

import org.junit.Test;

import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class TransactionDatesTest {
    @Test
    public void localDayAndPickerDayUseTheirOwnTimeZones() {
        long utcMidnight = TransactionDates.toPickerSelection("2026-01-01");
        assertEquals("2026-01-01", TransactionDates.fromPickerSelection(utcMidnight));
        assertEquals("2025-12-31", TransactionDates.inZone(utcMidnight, TimeZone.getTimeZone("GMT-08:00")));
        assertEquals("2026-01-01", TransactionDates.inZone(utcMidnight, TimeZone.getTimeZone("GMT+07:00")));
    }

    @Test
    public void validatesGregorianDaysAndFormatsVietnameseDisplay() {
        assertEquals("2024-02-29", TransactionDates.validDate("2024-02-29"));
        assertEquals("29/02/2024", TransactionDates.display("2024-02-29"));
        assertNull(TransactionDates.validDate("2025-02-29"));
        assertNull(TransactionDates.validDate("2026-04-31"));
        assertNull(TransactionDates.validDate("2026-2-01"));
        assertNull(TransactionDates.validDate("2026-02-01 00:00:00"));
        assertNull(TransactionDates.validDate(null));
    }

    @Test
    public void monthBoundsCrossLeapDaysAndYearEnds() {
        assertEquals("2024-02-01", TransactionDates.monthStart("2024-02-29"));
        assertEquals("2024-03-01", TransactionDates.offsetMonth("2024-02-01", 1));
        assertEquals("2027-01-01", TransactionDates.offsetMonth("2026-12-01", 1));
        assertEquals("2026-12-01", TransactionDates.offsetMonth("2027-01-01", -1));
    }

    @Test
    public void recurringDatesKeepOriginalAnchor() {
        assertEquals("2024-02-29", TransactionDates.nextOccurrence("2024-01-31", 31));
        assertEquals("2024-03-31", TransactionDates.nextOccurrence("2024-02-29", 31));
        assertEquals("2027-01-31", TransactionDates.nextOccurrence("2026-12-31", 31));
    }
}
