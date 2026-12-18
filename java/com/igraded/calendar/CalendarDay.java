package com.igraded.calendar;

import java.time.LocalDate;

public record CalendarDay(LocalDate date, boolean inMonth, boolean today, boolean weekend) {

    public int dayOfMonth() {
        return date.getDayOfMonth();
    }

    public String label() {
        return date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
                + ", " + date.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
                + " " + date.getDayOfMonth() + ", " + date.getYear();
    }
}
