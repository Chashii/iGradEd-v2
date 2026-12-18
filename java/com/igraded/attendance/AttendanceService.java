package com.igraded.attendance;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.school.CodeGenerator;
import com.igraded.school.JoinRequest;
import com.igraded.school.JoinRequestRepository;
import com.igraded.school.JoinStatus;
import com.igraded.school.Nameable;
import com.igraded.school.RosterSort;
import com.igraded.school.SchoolClass;
import com.igraded.school.SchoolClassRepository;
import com.igraded.school.Section;
import com.igraded.school.SectionRepository;
import com.igraded.school.Sex;
import com.igraded.school.Student;
import com.igraded.school.StudentRepository;
import com.igraded.security.Permissions;
import com.igraded.user.AppUser;
import com.igraded.user.UserService;

@Service
public class AttendanceService {

    public record SessionLine(Long id, String date, String time, boolean open, Counts counts) {
    }

    public record ClassPage(SchoolClass cls, Section section, List<SessionLine> sessions, Long openSessionId) {
    }

    /** One student in a session, with a current status. */
    public record EntryRow(Long studentId, String displayName, String lastName, String firstName, Sex sex,
                           String sexLabel, AttendanceStatus status, String time, String note)
            implements Nameable {
    }

    public record EntryGroup(String title, List<EntryRow> rows) {
    }

    public record LogLine(String when, String student, String change, String by, String reason) {
    }

    public record SessionView(Long id, Long classId, String subject, String sectionName, String date, String opened,
                              boolean open, int lateAfterMinutes, RosterSort sort, List<EntryGroup> groups,
                              Counts totals, int shown, List<LogLine> log) {
    }

    /** What a student sees before confirming a scan. */
    public record ScanPreview(String subject, String sectionName, boolean open, boolean onList, String teacher,
                              String when, String signedInAs) {
    }

    public record ScanResult(AttendanceStatus status, boolean alreadyMarked, String subject, String sectionName) {
    }

    public record MyAttendance(Student me, String sectionName, String adviserName, List<AttendanceStats.ClassCounts> byClass,
                               Counts totals, PieChart pie, List<String> waiting,
                               List<AttendanceStats.RecentLine> recent, String schoolYear) {
    }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH);

    private final AccessHelper access;
    private final AttendanceSessionRepository sessions;
    private final SchoolClassRepository classes;
    private final SectionRepository sections;
    private final StudentRepository students;
    private final JoinRequestRepository joins;
    private final AttendanceStats stats;
    private final UserService users;
    private final JdbcTemplate jdbc;
    private final ZoneId zone;

    public AttendanceService(AccessHelper access, AttendanceSessionRepository sessions, SchoolClassRepository classes,
                             SectionRepository sections, StudentRepository students, JoinRequestRepository joins,
                             AttendanceStats stats, UserService users, JdbcTemplate jdbc,
                             @Value("${igraded.timezone:Asia/Manila}") String timezone) {
        this.access = access;
        this.sessions = sessions;
        this.classes = classes;
        this.sections = sections;
        this.students = students;
        this.joins = joins;
        this.stats = stats;
        this.users = users;
        this.jdbc = jdbc;
        this.zone = ZoneId.of(timezone);
    }

    // Teacher side

    @Transactional(readOnly = true)
    public ClassPage classPage(Long actorId, Long classId) {
        AccessHelper.ClassAccess a = access.classAccess(actorId, classId);
        List<SessionLine> lines = new ArrayList<>();
        Long open = null;
        for (AttendanceSession s : sessions.findTop30ByClassIdOrderByOpenedAtDesc(classId)) {
            if (s.isOpen() && open == null) {
                open = s.getId();
            }
            lines.add(new SessionLine(s.getId(), s.getHeldOn().format(DATE), s.getOpenedAt().format(TIME),
                    s.isOpen(), sessionCounts(s.getId())));
        }
        return new ClassPage(a.cls(), a.section(), lines, open);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<SessionLine> latestSession(Long classId) {
        return sessions.findTop30ByClassIdOrderByOpenedAtDesc(classId).stream().findFirst()
                .map(s -> new SessionLine(s.getId(), s.getHeldOn().format(DATE), s.getOpenedAt().format(TIME),
                        s.isOpen(), sessionCounts(s.getId())));
    }

    @Transactional
    public Long open(Long actorId, Long classId, int lateAfterMinutes) {
        AccessHelper.ClassAccess a = access.classAccess(actorId, classId);
        if (a.cls().getSectionId() == null) {
            throw new IllegalArgumentException("This class has no section.");
        }
        var existing = sessions.findFirstByClassIdAndClosedAtIsNullOrderByOpenedAtDesc(classId);
        if (existing.isPresent()) {
            return existing.get().getId();
        }
        if (lateAfterMinutes < 0 || lateAfterMinutes > 180) {
            throw new IllegalArgumentException("Late after must be between 0 and 180 minutes.");
        }
        AttendanceSession s = sessions.save(new AttendanceSession(classId, LocalDateTime.now(zone),
                lateAfterMinutes, CodeGenerator.secret(), a.actor().getId()));
        jdbc.update("INSERT INTO attendance_entries (session_id, student_id, status) "
                + "SELECT CAST(? AS BIGINT), id, 'ABSENT' FROM students WHERE section_id = ? AND status = 'ACTIVE'",
                s.getId(), a.cls().getSectionId());
        return s.getId();
    }

    @Transactional
    public Long close(Long actorId, Long sessionId) {
        AttendanceSession s = session(sessionId);
        access.classAccess(actorId, s.getClassId());
        if (s.isOpen()) {
            s.close(LocalDateTime.now(zone));
        }
        return s.getClassId();
    }

    @Transactional(readOnly = true)
    public SessionView view(Long actorId, Long sessionId, RosterSort sort) {
        AttendanceSession s = session(sessionId);
        AccessHelper.ClassAccess a = access.classAccess(actorId, s.getClassId());

        List<EntryRow> rows = jdbc.query(
                "SELECT st.id, st.first_name, st.middle_name, st.last_name, st.sex, e.status, e.scanned_at, e.note "
                + "FROM attendance_entries e JOIN students st ON st.id = e.student_id WHERE e.session_id = ?",
                (rs, i) -> {
                    String sex = rs.getString(5);
                    Sex sx = sex == null ? null : Sex.valueOf(sex);
                    Timestamp ts = rs.getTimestamp(7);
                    return new EntryRow(rs.getLong(1), display(rs.getString(4), rs.getString(2), rs.getString(3)),
                            rs.getString(4), rs.getString(2), sx, sx == null ? "—" : sx.getLabel(),
                            AttendanceStatus.valueOf(rs.getString(6)),
                            ts == null ? "" : ts.toLocalDateTime().format(TIME), rs.getString(8));
                }, sessionId);

        List<EntryRow> sorted = sort.apply(rows);
        List<EntryGroup> groups = new ArrayList<>();
        if (sort == RosterSort.GROUPED) {
            addGroup(groups, "Boys", sorted, Sex.MALE);
            addGroup(groups, "Girls", sorted, Sex.FEMALE);
            addGroup(groups, "Sex not set", sorted, null);
        } else {
            groups.add(new EntryGroup(null, sorted));
        }

        Counts totals = Counts.NONE;
        for (EntryRow r : sorted) {
            totals = totals.plus(switch (r.status()) {
                case PRESENT -> new Counts(1, 0, 0, 0);
                case LATE -> new Counts(0, 1, 0, 0);
                case ABSENT -> new Counts(0, 0, 1, 0);
                case EXCUSED -> new Counts(0, 0, 0, 1);
            });
        }

        List<LogLine> log = jdbc.query(
                "SELECT l.changed_at, st.last_name, st.first_name, l.old_status, l.new_status, l.reason, u.full_name "
                + "FROM attendance_log l JOIN students st ON st.id = l.student_id "
                + "LEFT JOIN users u ON u.id = l.changed_by WHERE l.session_id = ? "
                + "ORDER BY l.changed_at DESC, l.id DESC LIMIT 40",
                (rs, i) -> new LogLine(rs.getTimestamp(1).toLocalDateTime().format(STAMP),
                        rs.getString(2) + ", " + rs.getString(3),
                        label(rs.getString(4)) + " → " + label(rs.getString(5)),
                        rs.getString(7) == null ? "Student scan" : rs.getString(7),
                        rs.getString(6)), sessionId);

        return new SessionView(s.getId(), s.getClassId(), a.cls().getSubject(), a.cls().getName(),
                s.getHeldOn().format(DATE), s.getOpenedAt().format(TIME), s.isOpen(), s.getLateAfterMinutes(),
                sort, groups, totals, sorted.size(), log);
    }

    @Transactional(readOnly = true)
    public String scanUrl(Long actorId, Long sessionId, String baseUrl) {
        AttendanceSession s = session(sessionId);
        access.classAccess(actorId, s.getClassId());
        if (!s.isOpen()) {
            throw new IllegalStateException("This session is closed.");
        }
        return baseUrl + "/attend/" + s.getId() + "?t=" + AttendanceToken.current(s.getSecret(), Instant.now());
    }

    @Transactional
    public void setStatus(Long actorId, Long sessionId, Long studentId, AttendanceStatus status, String reason) {
        AttendanceSession s = session(sessionId);
        AccessHelper.ClassAccess a = access.classAccess(actorId, s.getClassId());

        String note = reason == null || reason.isBlank() ? null : reason.trim();
        if (note != null && note.length() > 200) {
            throw new IllegalArgumentException("Keep the note to 200 characters.");
        }
        if (status == AttendanceStatus.EXCUSED && note == null) {
            throw new IllegalArgumentException("Add a short note for an excused absence, e.g. medical certificate.");
        }

        List<String> current = jdbc.query("SELECT status FROM attendance_entries WHERE session_id = ? AND student_id = ?",
                (rs, i) -> rs.getString(1), sessionId, studentId);
        if (current.isEmpty()) {
            throw new NoSuchElementException("That student is not in this session");
        }
        String old = current.get(0);
        if (old.equals(status.name()) && note == null) {
            return;
        }
        jdbc.update("UPDATE attendance_entries SET status = ?, note = ? WHERE session_id = ? AND student_id = ?",
                status.name(), note, sessionId, studentId);
        writeLog(sessionId, studentId, a.actor().getId(), old, status.name(), note);
    }

    // Student side

    @Transactional(readOnly = true)
    public ScanPreview preview(Long userId, Long sessionId) {
        Student me = studentOf(userId);
        AttendanceSession s = session(sessionId);
        SchoolClass c = classes.findById(s.getClassId()).orElseThrow(() -> new NoSuchElementException("No class"));
        boolean onList = onList(me, c);
        // A student who is not on the list learns nothing about the class
        String teacher = onList && c.getTeacherId() != null ? adviserName(c.getTeacherId()) : null;
        String when = onList ? DATE.format(s.getHeldOn()) : "";
        return new ScanPreview(onList ? c.getSubject() : "", onList ? c.getName() : "", s.isOpen(), onList, teacher,
                when, onList ? me.getFullName() : "");
    }

    @Transactional
    public ScanResult scan(Long userId, Long sessionId, String token) {
        AppUser user = users.requireActive(userId);
        if (!Permissions.canScan(user.getRole())) {
            throw new AccessDeniedException("Only students can scan");
        }
        Student me = studentOf(userId);
        AttendanceSession s = session(sessionId);
        SchoolClass c = classes.findById(s.getClassId()).orElseThrow(() -> new NoSuchElementException("No class"));

        if (!onList(me, c)) {
            throw new IllegalArgumentException("You are not on the list for this class.");
        }
        if (!s.isOpen()) {
            throw new IllegalArgumentException("This attendance is closed.");
        }
        if (!AttendanceToken.isValid(s.getSecret(), token, Instant.now())) {
            throw new IllegalArgumentException("This QR code has expired. Scan the screen again.");
        }

        jdbc.update("INSERT INTO attendance_entries (session_id, student_id, status) "
                + "SELECT CAST(? AS BIGINT), CAST(? AS BIGINT), 'ABSENT' WHERE NOT EXISTS "
                + "(SELECT 1 FROM attendance_entries WHERE session_id = ? AND student_id = ?)",
                sessionId, me.getId(), sessionId, me.getId());

        LocalDateTime now = LocalDateTime.now(zone);
        boolean late = Duration.between(s.getOpenedAt(), now).getSeconds() > s.getLateAfterMinutes() * 60L;
        AttendanceStatus result = late ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;

        int changed = jdbc.update("UPDATE attendance_entries SET status = ?, scanned_at = ? "
                + "WHERE session_id = ? AND student_id = ? AND status = 'ABSENT'",
                result.name(), Timestamp.valueOf(now), sessionId, me.getId());
        if (changed == 0) {
            String existing = jdbc.queryForObject("SELECT status FROM attendance_entries WHERE session_id = ? AND student_id = ?",
                    String.class, sessionId, me.getId());
            return new ScanResult(AttendanceStatus.valueOf(existing), true, c.getSubject(), c.getName());
        }
        writeLog(sessionId, me.getId(), null, AttendanceStatus.ABSENT.name(), result.name(), null);
        return new ScanResult(result, false, c.getSubject(), c.getName());
    }

    @Transactional(readOnly = true)
    public MyAttendance mine(Long userId) {
        Student me = studentOf(userId);
        String sectionName = null;
        String adviser = null;
        String schoolYear = null;
        if (me.getSectionId() != null) {
            Section s = sections.findById(me.getSectionId()).orElse(null);
            if (s != null) {
                schoolYear = s.getSchoolYear();
                sectionName = s.getDisplayName();
                adviser = s.getAdviserId() == null ? null : adviserName(s.getAdviserId());
            }
        }
        List<AttendanceStats.ClassCounts> byClass = stats.forStudent(me.getId());
        Counts totals = Counts.NONE;
        for (AttendanceStats.ClassCounts c : byClass) {
            totals = totals.plus(c.counts());
        }
        PieChart pie = PieChart.of(totals.present(), totals.late(), totals.absent(), totals.excused());

        List<String> waiting = new ArrayList<>();
        for (JoinRequest r : joins.findByStudentId(me.getId())) {
            if (r.getStatus() == JoinStatus.PENDING) {
                sections.findById(r.getSectionId()).ifPresent(sec -> waiting.add(sec.getDisplayName()));
            }
        }
        return new MyAttendance(me, sectionName, adviser, byClass, totals, pie, waiting, stats.recentForStudent(me.getId(), 6),
                schoolYear);
    }


    private String adviserName(Long adviserId) {
        return jdbc.query("SELECT full_name FROM users WHERE id = ?", (rs, i) -> rs.getString(1), adviserId)
                .stream().findFirst().orElse(null);
    }

    private AttendanceSession session(Long id) {
        return sessions.findById(id).orElseThrow(() -> new NoSuchElementException("No session " + id));
    }

    private Student studentOf(Long userId) {
        return students.findByUserId(userId).orElseThrow(() -> new AccessDeniedException("No student record"));
    }

    private static boolean onList(Student me, SchoolClass c) {
        return me.getStatus() == com.igraded.school.StudentStatus.ACTIVE && me.getSectionId() != null
                && me.getSectionId().equals(c.getSectionId());
    }

    private Counts sessionCounts(Long sessionId) {
        long[] n = new long[4];
        jdbc.query("SELECT status, COUNT(*) FROM attendance_entries WHERE session_id = ? GROUP BY status", rs -> {
            n[AttendanceStatus.valueOf(rs.getString(1)).ordinal()] = rs.getLong(2);
        }, sessionId);
        // ORDER: PRESENT, LATE, ABSENT, EXCUSED
        return new Counts(n[0], n[1], n[2], n[3]);
    }

    private void writeLog(Long sessionId, Long studentId, Long changedBy, String oldStatus, String newStatus, String reason) {
        jdbc.update("INSERT INTO attendance_log (session_id, student_id, changed_by, old_status, new_status, reason, changed_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                sessionId, studentId, changedBy, oldStatus, newStatus, reason, Timestamp.valueOf(LocalDateTime.now(zone)));
    }

    private static String display(String last, String first, String middle) {
        String mid = (middle == null || middle.isBlank()) ? "" : " " + middle.trim().charAt(0) + ".";
        return last + ", " + first + mid;
    }

    private static String label(String status) {
        return AttendanceStatus.valueOf(status).getLabel();
    }

    private static void addGroup(List<EntryGroup> groups, String title, List<EntryRow> sorted, Sex sex) {
        List<EntryRow> part = sorted.stream().filter(r -> r.sex() == sex).toList();
        if (!part.isEmpty()) {
            groups.add(new EntryGroup(title, part));
        }
    }
}
