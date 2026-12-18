package com.igraded.news;

import java.time.LocalDate;

public record AnnouncementView(String type, String label, String title, String body, String date,
                               String byline, String month, String day, String weekday, LocalDate eventOn) {
}
