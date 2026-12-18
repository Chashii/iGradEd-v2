package com.igraded.user;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.department.Department;
import com.igraded.department.DepartmentRepository;
import com.igraded.security.Permissions;

@Service
public class UserService {

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, DepartmentRepository departments, PasswordEncoder encoder) {
        this.users = users;
        this.departments = departments;
        this.encoder = encoder;
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean emailTaken(String email) {
        return users.existsByEmail(normalizeEmail(email));
    }

    @Transactional
    public AppUser create(String fullName, String email, String rawPassword, Role role) {
        return create(fullName, email, rawPassword, role, true);
    }

    @Transactional
    public AppUser create(String fullName, String email, String rawPassword, Role role, boolean approved) {
        AppUser user = new AppUser(
                fullName.trim(),
                normalizeEmail(email),
                encoder.encode(rawPassword),
                role);
        user.setApproved(approved);
        return users.save(user);
    }

    @Transactional
    public void resetPassword(Long id, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("A password needs at least 8 characters.");
        }
        AppUser u = users.findById(id).orElseThrow(() -> new NoSuchElementException("No user " + id));
        u.setPasswordHash(encoder.encode(rawPassword));
    }

    @Transactional(readOnly = true)
    public List<AppUser> pendingTeachers(Long actorId) {
        requireStaff(actorId);
        return users.findByRoleAndApprovedFalseOrderByCreatedOnAscFullNameAsc(Role.TEACHER);
    }

    @Transactional(readOnly = true)
    public long pendingTeacherCount() {
        return users.countByRoleAndApprovedFalse(Role.TEACHER);
    }

    @Transactional
    public void approveTeacher(Long actorId, Long id) {
        requireStaff(actorId);
        AppUser u = users.findById(id).orElseThrow(() -> new NoSuchElementException("No user " + id));
        if (u.getRole() == Role.TEACHER) {
            u.setApproved(true);
        }
    }

    @Transactional
    public void rejectTeacher(Long actorId, Long id) {
        requireStaff(actorId);
        AppUser u = users.findById(id).orElseThrow(() -> new NoSuchElementException("No user " + id));
        if (u.getRole() == Role.TEACHER && !u.isApproved()) {
            users.delete(u);
        }
    }

    @Transactional(readOnly = true)
    public AppUser requireActive(Long actorId) {
        AppUser actor = users.findById(actorId).orElseThrow(() -> new AccessDeniedException("Unknown user"));
        if (!actor.isEnabled() || !actor.isApproved()) {
            throw new AccessDeniedException("This account can't do that");
        }
        return actor;
    }

    @Transactional(readOnly = true)
    public AppUser requireStaff(Long actorId) {
        AppUser actor = users.findById(actorId).orElseThrow(() -> new AccessDeniedException("Unknown user"));
        if (!actor.isEnabled() || !Permissions.isStaff(actor.getRole())) {
            throw new AccessDeniedException("Only admins can do this");
        }
        return actor;
    }

    @Transactional(readOnly = true)
    public List<UserRow> rows() {
        Map<Long, String> names = departments.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Department::getName));
        return users.findAllByOrderByFullNameAsc().stream()
                .filter(u -> u.getRole() != Role.STUDENT)      // students are managed from the Master List
                .map(u -> new UserRow(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                        u.getDepartmentId(),
                        u.getDepartmentId() == null ? null : names.get(u.getDepartmentId()),
                        u.getCreatedOn()))
                .toList();
    }

    @Transactional
    public void changeRole(Long id, Role role) {
        AppUser user = users.findById(id).orElseThrow(() -> new NoSuchElementException("No user " + id));
        if (role == Role.STUDENT || user.getRole() == Role.STUDENT) {
            throw new IllegalArgumentException("Student accounts can't be changed to or from other roles.");
        }
        user.setRole(role);
    }

    @Transactional
    public void changeDepartment(Long id, Long departmentId) {
        AppUser user = users.findById(id).orElseThrow(() -> new NoSuchElementException("No user " + id));
        if (departmentId != null && !departments.existsById(departmentId)) {
            throw new NoSuchElementException("No department " + departmentId);
        }
        user.setDepartmentId(departmentId);
    }
}
