package com.igraded.notify;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.igraded.news.Announcement;
import com.igraded.news.AnnouncementRepository;
import com.igraded.notify.NotificationRules.Item;
import com.igraded.todo.Todo;
import com.igraded.todo.TodoRepository;
import com.igraded.user.AppUser;
import com.igraded.user.UserRepository;

@Service
public class NotificationService {

    public record Result(List<Item> items, int unread, long asOf) {
    }

    private final TodoRepository todos;
    private final AnnouncementRepository announcements;
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final ZoneId zone;

    public NotificationService(TodoRepository todos, AnnouncementRepository announcements, UserRepository users,
                               JdbcTemplate jdbc, @Value("${igraded.timezone:Asia/Manila}") String timezone) {
        this.todos = todos;
        this.announcements = announcements;
        this.users = users;
        this.jdbc = jdbc;
        this.zone = ZoneId.of(timezone);
    }

    public Result forUser(Long userId) {
        LocalDateTime now = LocalDateTime.now(zone);
        long asOf = now.atZone(zone).toInstant().toEpochMilli();
        AppUser me = users.findById(userId).orElse(null);
        if (me == null) {
            return new Result(List.of(), 0, asOf);
        }
        LocalDate today = now.toLocalDate();
        List<Item> items = new ArrayList<>();

        List<Todo> mine = todos.findByOwnerId(userId);
        Set<Long> assigners = new HashSet<>();
        for (Todo t : mine) {
            if (!t.isDone() && t.getAssignedBy() != null) {
                assigners.add(t.getAssignedBy());
            }
        }
        Map<Long, String> names = new HashMap<>();
        if (!assigners.isEmpty()) {
            for (AppUser u : users.findAllById(assigners)) {
                names.put(u.getId(), u.getFullName());
            }
        }
        for (Todo t : mine) {
            if (t.isDone()) {
                continue;
            }
            Item item = NotificationRules.forTask(t.getTitle(), t.getDueOn(), t.getCreatedAt(),
                    t.getAssignedBy() == null ? null : names.getOrDefault(t.getAssignedBy(), "an admin"), today);
            if (item != null) {
                items.add(item);
            }
        }

        for (Announcement a : announcements.visibleTo(today, me.getDepartmentId())) {
            if (userId.equals(a.getCreatedBy())) {
                continue;
            }
            Item item = NotificationRules.forAnnouncement(a.getKind().name(), a.getKind().getLabel(), a.getTitle(),
                    a.getBody(), a.getPublishedOn(), a.getEventOn(), a.getCreatedAt(), today);
            if (item != null) {
                items.add(item);
            }
        }

        LocalDateTime seen = seenAt(userId);
        List<Item> marked = new ArrayList<>();
        int unread = 0;
        for (Item item : NotificationRules.newestFirst(items)) {
            boolean isNew = NotificationRules.isUnread(item.at(), seen);
            if (isNew) {
                unread++;
            }
            marked.add(item.withUnread(isNew));
        }
        return new Result(marked, unread, asOf);
    }

    public int unreadCount(Long userId) {
        return forUser(userId).unread();
    }

    public void markSeen(Long userId, long asOf) {
        if (asOf <= 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(zone);
        LocalDateTime wanted = LocalDateTime.ofInstant(Instant.ofEpochMilli(asOf), zone);
        if (wanted.isAfter(now)) {
            wanted = now;
        }
        LocalDateTime current = seenAt(userId);
        if (current != null && !wanted.isAfter(current)) {
            return;
        }
        jdbc.update("UPDATE users SET notifications_seen_at = ? WHERE id = ?", Timestamp.valueOf(wanted), userId);
    }

    private LocalDateTime seenAt(Long userId) {
        List<Timestamp> rows = jdbc.query("SELECT notifications_seen_at FROM users WHERE id = ?",
                (rs, i) -> rs.getTimestamp(1), userId);
        if (rows.isEmpty() || rows.get(0) == null) {
            return null;
        }
        return rows.get(0).toLocalDateTime();
    }
}
