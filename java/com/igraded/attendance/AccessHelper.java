package com.igraded.attendance;

import java.util.NoSuchElementException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import com.igraded.school.SchoolClass;
import com.igraded.school.SchoolClassRepository;
import com.igraded.school.Section;
import com.igraded.school.SectionRepository;
import com.igraded.security.Permissions;
import com.igraded.user.AppUser;
import com.igraded.user.UserService;

@Component
public class AccessHelper {

    record ClassAccess(AppUser actor, SchoolClass cls, Section section) {
    }

    private final UserService users;
    private final SchoolClassRepository classes;
    private final SectionRepository sections;

    public AccessHelper(UserService users, SchoolClassRepository classes, SectionRepository sections) {
        this.users = users;
        this.classes = classes;
        this.sections = sections;
    }

    ClassAccess classAccess(Long actorId, Long classId) {
        AppUser actor = users.requireActive(actorId);
        SchoolClass c = classes.findById(classId).orElseThrow(() -> new NoSuchElementException("No class " + classId));
        Section s = c.getSectionId() == null ? null : sections.findById(c.getSectionId()).orElse(null);
        Long adviser = s == null ? null : s.getAdviserId();
        if (!Permissions.canRunAttendance(actor.getRole(), actor.getId(), c.getTeacherId(), adviser)) {
            throw new AccessDeniedException("Not your class");
        }
        return new ClassAccess(actor, c, s);
    }
}
