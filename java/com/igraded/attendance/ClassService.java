package com.igraded.attendance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.school.SchoolClass;
import com.igraded.school.SchoolClassRepository;
import com.igraded.school.Section;
import com.igraded.school.SectionRepository;
import com.igraded.school.StudentRepository;
import com.igraded.school.StudentStatus;
import com.igraded.security.Permissions;
import com.igraded.user.AppUser;
import com.igraded.user.UserRepository;
import com.igraded.user.UserService;

@Service
public class ClassService {

    public record ClassCard(Long id, String subject, String sectionName, Long sectionId, long students,
                            Long openSessionId, boolean mine) {
    }

    /** One class shown on a section's page. canRun = the current person can open its attendance. */
    public record SectionClass(Long id, String subject, String teacherName, boolean canRun) {
    }

    private final SchoolClassRepository classes;
    private final SectionRepository sections;
    private final StudentRepository students;
    private final AttendanceSessionRepository sessions;
    private final UserRepository users;
    private final UserService userService;
    private final AccessHelper access;

    public ClassService(SchoolClassRepository classes, SectionRepository sections, StudentRepository students,
                        AttendanceSessionRepository sessions, UserRepository users, UserService userService,
                        AccessHelper access) {
        this.classes = classes;
        this.sections = sections;
        this.students = students;
        this.sessions = sessions;
        this.users = users;
        this.userService = userService;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<ClassCard> myClasses(Long actorId) {
        AppUser actor = teacherLike(actorId);
        Map<Long, SchoolClass> found = new LinkedHashMap<>();
        for (SchoolClass c : classes.findByTeacherIdOrderByNameAscSubjectAsc(actor.getId())) {
            found.put(c.getId(), c);
        }
        List<Long> advised = sections.findByAdviserId(actor.getId()).stream().map(Section::getId).toList();
        if (!advised.isEmpty()) {
            for (SchoolClass c : classes.findBySectionIdInOrderByNameAscSubjectAsc(advised)) {
                found.putIfAbsent(c.getId(), c);
            }
        }
        List<ClassCard> out = new ArrayList<>();
        for (SchoolClass c : found.values()) {
            Long open = sessions.findFirstByClassIdAndClosedAtIsNullOrderByOpenedAtDesc(c.getId())
                    .map(AttendanceSession::getId).orElse(null);
            long count = c.getSectionId() == null ? 0
                    : students.countBySectionIdAndStatus(c.getSectionId(), StudentStatus.ACTIVE);
            out.add(new ClassCard(c.getId(), c.getSubject(), c.getName(), c.getSectionId(), count, open,
                    c.getTeacherId().equals(actor.getId())));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<SectionClass> classesOfSection(Long actorId, Long sectionId) {
        AppUser actor = teacherLike(actorId);
        Section s = sections.findById(sectionId).orElseThrow(() -> new NoSuchElementException("No section " + sectionId));
        List<SchoolClass> list = classes.findBySectionIdOrderBySubjectAsc(sectionId);
        Map<Long, String> names = users.findAllById(list.stream().map(SchoolClass::getTeacherId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(AppUser::getId, AppUser::getFullName));
        return list.stream().map(c -> new SectionClass(c.getId(), c.getSubject(), names.get(c.getTeacherId()),
                Permissions.canRunAttendance(actor.getRole(), actor.getId(), c.getTeacherId(), s.getAdviserId()))).toList();
    }

    @Transactional
    public SchoolClass add(Long actorId, Long sectionId, String subject) {
        AppUser actor = teacherLike(actorId);
        if (!Permissions.canAddClass(actor.getRole())) {
            throw new AccessDeniedException("Not allowed");
        }
        Section s = sections.findById(sectionId).orElseThrow(() -> new IllegalArgumentException("Choose a section."));
        String sub = subject == null ? "" : subject.trim();
        if (sub.length() < 2 || sub.length() > 80) {
            throw new IllegalArgumentException("Subject must be 2 to 80 characters.");
        }
        if (classes.existsByTeacherIdAndSectionIdAndSubjectIgnoreCase(actor.getId(), sectionId, sub)) {
            throw new IllegalArgumentException("You already have " + sub + " for " + s.getDisplayName() + ".");
        }
        return classes.save(new SchoolClass(actor.getId(), s, sub));
    }

    @Transactional
    public void delete(Long actorId, Long classId) {
        AccessHelper.ClassAccess a = access.classAccess(actorId, classId);
        classes.delete(a.cls());
    }

    @Transactional(readOnly = true)
    public List<Section> allSections(Long actorId) {
        teacherLike(actorId);
        return sections.findAllByOrderByGradeLevelAscNameAsc();
    }

    private AppUser teacherLike(Long actorId) {
        AppUser a = userService.requireActive(actorId);
        if (!Permissions.isTeacherLike(a.getRole())) {
            throw new AccessDeniedException("Teachers only");
        }
        return a;
    }
}
