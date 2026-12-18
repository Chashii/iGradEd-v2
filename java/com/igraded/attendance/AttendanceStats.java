package com.igraded.attendance;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class AttendanceStats {

    /** One subject's totals for one student. */
    public record ClassCounts(Long classId, String subject, String className, Counts counts) {
    }

    /** One recent record on a student's own page. */
    public record RecentLine(String subject, String when, String css, String label) {
    }

    private static final java.time.format.DateTimeFormatter DAY =
            java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d", java.util.Locale.ENGLISH);
    private static final java.time.format.DateTimeFormatter CLOCK =
            java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH);

    private final JdbcTemplate jdbc;

    public AttendanceStats(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Per-student totals for a section, optionally for one class, between two dates (inclusive). */
    public Map<Long, Counts> byStudent(Long sectionId, Long classIdOrNull, LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
                "SELECT e.student_id, e.status, COUNT(*) FROM attendance_entries e "
                + "JOIN attendance_sessions s ON s.id = e.session_id "
                + "JOIN classes c ON c.id = s.class_id "
                + "WHERE c.section_id = ? AND s.held_on >= ? AND s.held_on <= ? ");
        List<Object> args = new ArrayList<>(List.of(sectionId, Date.valueOf(from), Date.valueOf(to)));
        if (classIdOrNull != null) {
            sql.append("AND c.id = ? ");
            args.add(classIdOrNull);
        }
        sql.append("GROUP BY e.student_id, e.status");

        Map<Long, Counts> out = new HashMap<>();
        jdbc.query(sql.toString(), rs -> {
            Long student = rs.getLong(1);
            out.merge(student, one(rs.getString(2), rs.getLong(3)), Counts::plus);
        }, args.toArray());
        return out;
    }

    /** A student's own totals, one line per class they have attendance in. */
    public List<ClassCounts> forStudent(Long studentId) {
        Map<Long, String[]> names = new LinkedHashMap<>();
        Map<Long, Counts> totals = new HashMap<>();
        jdbc.query("SELECT c.id, c.subject, c.name, e.status, COUNT(*) FROM attendance_entries e "
                + "JOIN attendance_sessions s ON s.id = e.session_id "
                + "JOIN classes c ON c.id = s.class_id "
                + "WHERE e.student_id = ? GROUP BY c.id, c.subject, c.name, e.status "
                + "ORDER BY c.subject", rs -> {
            Long classId = rs.getLong(1);
            names.putIfAbsent(classId, new String[] {rs.getString(2), rs.getString(3)});
            totals.merge(classId, one(rs.getString(4), rs.getLong(5)), Counts::plus);
        }, studentId);

        List<ClassCounts> out = new ArrayList<>();
        names.forEach((id, n) -> out.add(new ClassCounts(id, n[0], n[1], totals.get(id))));
        return out;
    }

    /** A student's latest records, newest first. Own records only. */
    public List<RecentLine> recentForStudent(Long studentId, int limit) {
        return jdbc.query("SELECT c.subject, s.held_on, e.scanned_at, e.status FROM attendance_entries e "
                + "JOIN attendance_sessions s ON s.id = e.session_id "
                + "JOIN classes c ON c.id = s.class_id "
                + "WHERE e.student_id = ? ORDER BY s.held_on DESC, s.opened_at DESC LIMIT ?", (rs, i) -> {
            AttendanceStatus st = AttendanceStatus.valueOf(rs.getString(4));
            String when = DAY.format(rs.getDate(2).toLocalDate());
            if (rs.getTimestamp(3) != null) {
                when += " · " + CLOCK.format(rs.getTimestamp(3).toLocalDateTime());
            }
            return new RecentLine(rs.getString(1), when, st.getCss(), st.getLabel());
        }, studentId, limit);
    }

    private static Counts one(String status, long n) {
        return switch (AttendanceStatus.valueOf(status)) {
            case PRESENT -> new Counts(n, 0, 0, 0);
            case LATE -> new Counts(0, n, 0, 0);
            case ABSENT -> new Counts(0, 0, n, 0);
            case EXCUSED -> new Counts(0, 0, 0, n);
        };
    }
}
