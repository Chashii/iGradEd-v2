package com.igraded.school;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.attendance.AttendanceStats;
import com.igraded.attendance.Counts;

@Service
public class RosterService {

    public record StudentRow(Long id, String displayName, String lastName, String firstName, Sex sex, String sexLabel,
                             String lrn, String studentNo, StudentStatus status, String statusLabel,
                             boolean hasAccount, Counts counts) implements Nameable {
    }

    public record Group(String title, List<StudentRow> rows) {
    }

    public record RosterView(Section section, boolean canManage, RosterSort sort, List<Group> groups,
                             long shown, long boys, long girls, long inactive, Counts totals) {
    }

    public record ImportResult(int added, List<String> problems) {
    }

    private static final int MAX_IMPORT_LINES = 200;

    private final SectionService sections;
    private final StudentRepository students;
    private final AttendanceStats stats;

    public RosterService(SectionService sections, StudentRepository students, AttendanceStats stats) {
        this.sections = sections;
        this.students = students;
        this.stats = stats;
    }

    @Transactional(readOnly = true)
    public RosterView roster(Long actorId, Long sectionId, RosterSort sort, Long classIdOrNull,
                             LocalDate from, LocalDate to, boolean showInactive) {
        SectionService.Access access = sections.viewable(actorId, sectionId);
        Map<Long, Counts> counts = stats.byStudent(sectionId, classIdOrNull, from, to);

        List<Student> all = students.findBySectionId(sectionId);
        long inactive = all.stream().filter(s -> s.getStatus() != StudentStatus.ACTIVE).count();

        List<StudentRow> rows = new ArrayList<>();
        for (Student s : all) {
            if (s.getStatus() == StudentStatus.ACTIVE || showInactive) {
                rows.add(row(s, counts.getOrDefault(s.getId(), Counts.NONE)));
            }
        }
        List<StudentRow> sorted = sort.apply(rows);

        List<Group> groups = new ArrayList<>();
        if (sort == RosterSort.GROUPED) {
            addGroup(groups, "Boys", sorted, Sex.MALE);
            addGroup(groups, "Girls", sorted, Sex.FEMALE);
            addGroup(groups, "Sex not set", sorted, null);
        } else {
            groups.add(new Group(null, sorted));
        }

        Counts totals = Counts.NONE;
        for (StudentRow r : sorted) {
            totals = totals.plus(r.counts());
        }
        long boys = rows.stream().filter(r -> r.sex() == Sex.MALE).count();
        long girls = rows.stream().filter(r -> r.sex() == Sex.FEMALE).count();
        return new RosterView(access.section(), access.canManage(), sort, groups, sorted.size(), boys, girls, inactive, totals);
    }

    @Transactional(readOnly = true)
    public StudentForm formFor(Long actorId, Long studentId) {
        return StudentForm.of(editable(actorId, studentId));
    }

    @Transactional(readOnly = true)
    public Student student(Long actorId, Long studentId) {
        return editable(actorId, studentId);
    }

    @Transactional
    public Student add(Long actorId, Long sectionId, StudentForm form) {
        sections.manageable(actorId, sectionId);
        Student s = new Student(req(form.getFirstName(), "First name"), blankToNull(form.getMiddleName()),
                req(form.getLastName(), "Last name"), parseSex(form.getSex(), true));
        s.setSectionId(sectionId);
        applyDetails(s, form, null);
        return students.save(s);
    }

    @Transactional
    public Student update(Long actorId, Long studentId, StudentForm form) {
        Student s = editable(actorId, studentId);
        s.setFirstName(req(form.getFirstName(), "First name"));
        s.setLastName(req(form.getLastName(), "Last name"));
        s.setMiddleName(blankToNull(form.getMiddleName()));
        s.setSex(parseSex(form.getSex(), true));
        applyDetails(s, form, studentId);
        try {
            s.setStatus(StudentStatus.valueOf(form.getStatus()));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Choose a status from the list.");
        }
        return s;
    }

    @Transactional
    public ImportResult importList(Long actorId, Long sectionId, String text) {
        sections.manageable(actorId, sectionId);
        List<String> problems = new ArrayList<>();
        int added = 0;
        String[] lines = text == null ? new String[0] : text.split("\\R");
        int lineNo = 0;
        for (String raw : lines) {
            lineNo++;
            if (raw.isBlank()) {
                continue;
            }
            if (lineNo > MAX_IMPORT_LINES) {
                problems.add("Only the first " + MAX_IMPORT_LINES + " lines are imported at a time.");
                break;
            }
            String[] p = raw.split("[,\\t]");
            if (p.length < 3) {
                problems.add("Line " + lineNo + ": use  Last name, First name, M or F, LRN");
                continue;
            }
            StudentForm f = new StudentForm();
            f.setLastName(p[0].trim());
            f.setFirstName(p[1].trim());
            String sx = p[2].trim().toUpperCase();
            f.setSex(sx.startsWith("M") ? "MALE" : sx.startsWith("F") ? "FEMALE" : "");
            f.setLrn(p.length > 3 ? p[3].trim() : null);
            try {
                add(actorId, sectionId, f);
                students.flush();
                added++;
            } catch (IllegalArgumentException e) {
                problems.add("Line " + lineNo + ": " + e.getMessage());
            }
        }
        return new ImportResult(added, problems);
    }

    private Student editable(Long actorId, Long studentId) {
        Student s = students.findById(studentId).orElseThrow(() -> new NoSuchElementException("No student " + studentId));
        if (s.getSectionId() == null) {
            throw new AccessDeniedException("This student has not joined a section yet");
        }
        sections.manageable(actorId, s.getSectionId());
        return s;
    }

    private void applyDetails(Student s, StudentForm form, Long selfId) {
        String lrn = Lrn.clean(form.getLrn());
        if (lrn != null) {
            if (!Lrn.isValid(lrn)) {
                throw new IllegalArgumentException("An LRN is exactly 12 digits.");
            }
            boolean clash = selfId == null ? students.existsByLrn(lrn) : students.existsByLrnAndIdNot(lrn, selfId);
            if (clash) {
                throw new IllegalArgumentException("Another student already has this LRN.");
            }
        }
        s.setLrn(lrn);

        String no = blankToNull(form.getStudentNo());
        if (no != null && no.length() > 20) {
            throw new IllegalArgumentException("School ID must be 20 characters or fewer.");
        }
        s.setStudentNo(no);
    }

    private StudentRow row(Student s, Counts counts) {
        return new StudentRow(s.getId(), s.getDisplayName(), s.getLastName(), s.getFirstName(), s.getSex(),
                s.getSex() == null ? "—" : s.getSex().getLabel(), s.getLrn(), s.getStudentNo(),
                s.getStatus(), s.getStatus().getLabel(), s.getUserId() != null, counts);
    }

    private static void addGroup(List<Group> groups, String title, List<StudentRow> sorted, Sex sex) {
        List<StudentRow> part = sorted.stream().filter(r -> r.sex() == sex).toList();
        if (!part.isEmpty()) {
            groups.add(new Group(title, part));
        }
    }

    private static String req(String v, String what) {
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException(what + " is required.");
        }
        if (v.trim().length() > 60) {
            throw new IllegalArgumentException(what + " must be 60 characters or fewer.");
        }
        return v.trim();
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private static Sex parseSex(String v, boolean required) {
        if (v == null || v.isBlank()) {
            if (required) {
                throw new IllegalArgumentException("Choose Male or Female.");
            }
            return null;
        }
        try {
            return Sex.valueOf(v);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Choose Male or Female.");
        }
    }
}
