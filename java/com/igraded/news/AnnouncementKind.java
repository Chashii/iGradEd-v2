package com.igraded.news;

import java.util.Locale;

public enum AnnouncementKind {
    NEWS("News"),
    EVENT("Event"),
    MEETING("Meeting"),
    URGENT("Urgent");

    private final String label;

    AnnouncementKind(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String css() {
        return name().toLowerCase(Locale.ROOT);
    }
}
