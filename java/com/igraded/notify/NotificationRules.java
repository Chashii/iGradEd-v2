package com.igraded.notify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class NotificationRules {

    public static final int DEADLINE_DAYS = 3;
    public static final int OVERDUE_DAYS = 7;
    public static final int NEW_DAYS = 14;
    public static final int MAX_ITEMS = 30;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    private static final int DETAIL_CHARS = 90;

    public record Item(String kind, String css, String title, String detail, String link,
                       LocalDateTime at, boolean unread) {

        public Item withUnread(boolean value) {
            return new Item(kind, css, title, detail, link, at, value);
        }
    }

    private NotificationRules() {
    }

    public static Item forTask(String title, LocalDate due, LocalDateTime createdAt,
                               String assignerName, LocalDate today) {
        String from = assignerName == null || assignerName.isBlank() ? null : assignerName;

        if (due != null) {
            long days = ChronoUnit.DAYS.between(today, due);
            if (days <= DEADLINE_DAYS && days >= -OVERDUE_DAYS) {
                boolean late = days < 0;
                LocalDateTime reminderStarts = due.minusDays(DEADLINE_DAYS).atStartOfDay();
                LocalDateTime at = createdAt.isAfter(reminderStarts) ? createdAt : reminderStarts;
                String detail = dueText(days) + (from == null ? "" : " · from " + from);
                return new Item(late ? "Overdue" : "Deadline", late ? "overdue" : "deadline",
                        title, detail, "/#todo", at, false);
            }
        }

        boolean recent = !createdAt.toLocalDate().isBefore(today.minusDays(NEW_DAYS));
        if (from != null && recent) {
            String detail = "From " + from + (due == null ? "" : " · due " + due.format(DAY));
            return new Item("New task", "task", title, detail, "/#todo", createdAt, false);
        }
        return null;
    }

    public static Item forAnnouncement(String kindName, String kindLabel, String title, String body,
                                       LocalDate publishedOn, LocalDate eventOn, LocalDateTime postedAt,
                                       LocalDate today) {
        if ("NEWS".equals(kindName)) {
            return null;
        }
        LocalDateTime starts = publishedOn.atStartOfDay();
        LocalDateTime at = postedAt != null && postedAt.isAfter(starts) ? postedAt : starts;
        if (at.toLocalDate().isBefore(today.minusDays(NEW_DAYS))) {
            return null;
        }
        String detail = (eventOn == null ? "" : "On " + eventOn.format(DAY) + " · ") + shorten(body);
        return new Item(kindLabel, kindName.toLowerCase(Locale.ROOT), title, detail, "/", at, false);
    }

    public static String dueText(long days) {
        if (days == 0) {
            return "Due today";
        }
        if (days == 1) {
            return "Due tomorrow";
        }
        if (days > 1) {
            return "Due in " + days + " days";
        }
        long late = -days;
        return "Overdue by " + late + (late == 1 ? " day" : " days");
    }

    public static boolean isUnread(LocalDateTime at, LocalDateTime seenAt) {
        return seenAt == null || at.isAfter(seenAt);
    }

    public static List<Item> newestFirst(List<Item> items) {
        return items.stream()
                .sorted(Comparator.comparing(Item::at).reversed())
                .limit(MAX_ITEMS)
                .toList();
    }

    private static String shorten(String text) {
        String clean = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (clean.length() <= DETAIL_CHARS) {
            return clean;
        }
        return clean.substring(0, DETAIL_CHARS - 1).stripTrailing() + "…";
    }
}
