package com.igraded.calendar;

import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public record CalendarMonth(YearMonth month, List<List<CalendarDay>> weeks,
                            YearMonth previous, YearMonth next, boolean current) {

    public String title() {
        return month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear();
    }

    public static List<String> weekdayLabels() {
        return List.of("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat");
    }
}
