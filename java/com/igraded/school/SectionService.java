package com.igraded.school;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.security.Permissions;
import com.igraded.user.AppUser;
import com.igraded.user.Role;
import com.igraded.user.UserRepository;
import com.igraded.user.UserService;

@Service
public class SectionService {

    static final int JOIN_CODE_DAYS = 14;

    public record SectionCard(Long id, String displayName, String schoolYear, String adviserName,
                              long students, long boys, long girls, long pending, String myRole) {
    }

    public record Adviser(Long id, String name) {
    }

    public record Access(Section section, AppUser actor, boolean canManage) {
    }

    private final SectionRepository sections;
    private final StudentRepository students;
    private final JoinRequestRepository joins;
    private final SchoolClassRepository classes;
    private final UserRepository users;
    private final UserService userService;
    private final ZoneId zone;

    public SectionService(SectionRepository sections, StudentRepository students, JoinRequestRepository joins,
                          SchoolClassRepository classes, UserRepository users, UserService userService,
                          @Value("${igraded.timezone:Asia/Manila}") String timezone) {
        this.sections = sections;
        this.students = students;
        this.joins = joins;
        this.classes = classes;
        this.users = users;
        this.userService = userService;
        this.zone = ZoneId.of(timezone);
    }

    @Transactional(readOnly = true)
    public List<SectionCard> cards(Long actorId) {
        AppUser actor = teacherLike(actorId);
        List<Section> visible;
        Map<Long, String> role = new LinkedHashMap<>();

        if (Permissions.isStaff(actor.getRole())) {
            visible = sections.findAllByOrderByGradeLevelAscNameAsc();
            visible.forEach(s -> role.put(s.getId(), "Admin"));
        } else {
            Set<Long> ids = new java.util.LinkedHashSet<>();
            for (Section s : sections.findByAdviserId(actor.getId())) {
                ids.add(s.getId());
                role.put(s.getId(), "Adviser");
            }
            for (SchoolClass c : classes.findByTeacherIdOrderByNameAscSubjectAsc(actor.getId())) {
                if (c.getSectionId() != null && ids.add(c.getSectionId())) {
                    role.put(c.getSectionId(), "Teaches");
                }
            }
            visible = sections.findAllById(ids).stream()
                    .sorted(java.util.Comparator.comparing(Section::getGradeLevel).thenComparing(Section::getName))
                    .toList();
        }

        Map<Long, String> adviserNames = users.findAllById(
                visible.stream().map(Section::getAdviserId).filter(java.util.Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(AppUser::getId, AppUser::getFullName));

        return visible.stream().map(s -> {
            boolean manage = Permissions.canManageSection(actor.getRole(), actor.getId(), s.getAdviserId());
            return new SectionCard(s.getId(), s.getDisplayName(), s.getSchoolYear(),
                    s.getAdviserId() == null ? null : adviserNames.get(s.getAdviserId()),
                    students.countBySectionIdAndStatus(s.getId(), StudentStatus.ACTIVE),
                    students.countBySectionIdAndStatusAndSex(s.getId(), StudentStatus.ACTIVE, Sex.MALE),
                    students.countBySectionIdAndStatusAndSex(s.getId(), StudentStatus.ACTIVE, Sex.FEMALE),
                    manage ? joins.countBySectionIdAndStatus(s.getId(), JoinStatus.PENDING) : 0,
                    role.get(s.getId()));
        }).toList();
    }

    @Transactional(readOnly = true)
    public Access viewable(Long actorId, Long sectionId) {
        AppUser actor = teacherLike(actorId);
        Section s = find(sectionId);
        boolean teaches = classes.existsBySectionIdAndTeacherId(sectionId, actor.getId());
        if (!Permissions.canViewSection(actor.getRole(), actor.getId(), s.getAdviserId(), teaches)) {
            throw new AccessDeniedException("Not your section");
        }
        return new Access(s, actor, Permissions.canManageSection(actor.getRole(), actor.getId(), s.getAdviserId()));
    }

    @Transactional(readOnly = true)
    public Section manageable(Long actorId, Long sectionId) {
        AppUser actor = teacherLike(actorId);
        Section s = find(sectionId);
        if (!Permissions.canManageSection(actor.getRole(), actor.getId(), s.getAdviserId())) {
            throw new AccessDeniedException("Only the adviser or an admin can do this");
        }
        return s;
    }

    @Transactional(readOnly = true)
    public List<Adviser> adviserChoices(Long actorId) {
        userService.requireStaff(actorId);
        return users.findByApprovedTrueAndEnabledTrueAndRoleInOrderByFullNameAsc(
                List.of(Role.TEACHER, Role.ADMIN)).stream()
                .map(u -> new Adviser(u.getId(), u.getFullName())).toList();
    }

    @Transactional(readOnly = true)
    public String adviserName(Section s) {
        return s.getAdviserId() == null ? null
                : users.findById(s.getAdviserId()).map(AppUser::getFullName).orElse(null);
    }

    @Transactional
    public Section create(Long actorId, String name, String gradeLevel, String schoolYear, Long adviserId) {
        AppUser actor = userService.requireStaff(actorId);
        if (!Permissions.canCreateSection(actor.getRole())) {
            throw new AccessDeniedException("Only admins can create sections");
        }
        String n = clean(name, "Section name", 60);
        String g = clean(gradeLevel, "Grade level", 20);
        String y = clean(schoolYear, "School year", 9);
        if (adviserId != null) {
            checkAdviser(adviserId);
        }
        if (sections.existsBySchoolYearAndGradeLevelIgnoreCaseAndNameIgnoreCase(y, g, n)) {
            throw new IllegalArgumentException("That section already exists for " + y + ".");
        }
        return sections.save(new Section(n, g, y, adviserId));
    }

    @Transactional
    public void setAdviser(Long actorId, Long sectionId, Long adviserId) {
        userService.requireStaff(actorId);
        Section s = find(sectionId);
        if (adviserId != null) {
            checkAdviser(adviserId);
        }
        s.setAdviserId(adviserId);
    }

    @Transactional
    public Section newJoinCode(Long actorId, Long sectionId) {
        Section s = manageable(actorId, sectionId);
        String code;
        int tries = 0;
        do {
            code = CodeGenerator.joinCode();
        } while (sections.existsByJoinCode(code) && ++tries < 10);
        s.setJoinCode(code);
        s.setJoinExpiresAt(LocalDateTime.now(zone).plusDays(JOIN_CODE_DAYS));
        return s;
    }

    @Transactional
    public void turnOffJoining(Long actorId, Long sectionId) {
        Section s = manageable(actorId, sectionId);
        s.setJoinCode(null);
        s.setJoinExpiresAt(null);
    }

    Section find(Long id) {
        return sections.findById(id).orElseThrow(() -> new NoSuchElementException("No section " + id));
    }

    AppUser teacherLike(Long actorId) {
        AppUser actor = userService.requireActive(actorId);
        if (!Permissions.isTeacherLike(actor.getRole())) {
            throw new AccessDeniedException("Teachers only");
        }
        return actor;
    }

    private void checkAdviser(Long adviserId) {
        AppUser a = users.findById(adviserId).orElseThrow(() -> new IllegalArgumentException("Choose an adviser from the list."));
        if (a.getRole() == Role.STUDENT || !a.isApproved()) {
            throw new IllegalArgumentException("Choose an approved teacher as adviser.");
        }
    }

    static String clean(String value, String what, int max) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            throw new IllegalArgumentException(what + " is required.");
        }
        if (v.length() > max) {
            throw new IllegalArgumentException(what + " must be " + max + " characters or fewer.");
        }
        return v;
    }
}
