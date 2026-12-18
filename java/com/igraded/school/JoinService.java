package com.igraded.school;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.security.Permissions;
import com.igraded.user.AppUser;
import com.igraded.user.UserService;

@Service
public class JoinService {

    /** An existing roster entry (no account yet) that looks like the same person. */
    public record Match(Long studentId, String displayName, String lrn) {
    }

    public record Pending(Long requestId, String name, String sexLabel, String studentNo, String when,
                          List<Match> matches) {
    }

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH);

    private final SectionRepository sections;
    private final SectionService sectionService;
    private final StudentRepository students;
    private final JoinRequestRepository joins;
    private final UserService users;
    private final ZoneId zone;

    public JoinService(SectionRepository sections, SectionService sectionService, StudentRepository students,
                       JoinRequestRepository joins, UserService users,
                       @Value("${igraded.timezone:Asia/Manila}") String timezone) {
        this.sections = sections;
        this.sectionService = sectionService;
        this.students = students;
        this.joins = joins;
        this.users = users;
        this.zone = ZoneId.of(timezone);
    }

    // Student side

    /** The section a code leads to, only if joining is open. */
    @Transactional(readOnly = true)
    public Optional<Section> openSection(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return sections.findByJoinCode(code.trim().toUpperCase(Locale.ROOT))
                .filter(s -> s.isJoinOpen(LocalDateTime.now(zone)));
    }

    @Transactional
    public Section request(Long userId, String code) {
        AppUser user = users.requireActive(userId);
        if (!Permissions.canScan(user.getRole())) {
            throw new AccessDeniedException("Only students can join a section");
        }
        Student me = students.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("This account has no student record"));
        Section section = openSection(code).orElseThrow(() ->
                new IllegalArgumentException("That join code is not valid, or joining is closed. Ask your adviser for a new QR."));

        if (me.getSectionId() != null) {
            throw new IllegalArgumentException(me.getSectionId().equals(section.getId())
                    ? "You are already in this section."
                    : "You already belong to a section. Ask an admin to move you.");
        }

        LocalDateTime now = LocalDateTime.now(zone);
        Optional<JoinRequest> existing = joins.findBySectionIdAndStudentId(section.getId(), me.getId());
        if (existing.isPresent()) {
            JoinRequest r = existing.get();
            if (r.getStatus() == JoinStatus.PENDING) {
                throw new IllegalArgumentException("Your request is already waiting for your adviser.");
            }
            r.reopen(now);
        } else {
            joins.save(new JoinRequest(section.getId(), me.getId(), now));
        }
        return section;
    }

    // Adviser side

    @Transactional(readOnly = true)
    public List<Pending> pending(Long actorId, Long sectionId) {
        sectionService.manageable(actorId, sectionId);
        List<Student> roster = students.findBySectionIdAndStatus(sectionId, StudentStatus.ACTIVE);

        List<Pending> out = new ArrayList<>();
        for (JoinRequest r : joins.findBySectionIdAndStatusOrderByCreatedAtAsc(sectionId, JoinStatus.PENDING)) {
            Student who = students.findById(r.getStudentId()).orElse(null);
            if (who == null) {
                continue;
            }
            List<Match> matches = roster.stream()
                    .filter(e -> e.getUserId() == null && sameName(e, who))
                    .map(e -> new Match(e.getId(), e.getDisplayName(), e.getLrn()))
                    .toList();
            out.add(new Pending(r.getId(), who.getFullName(),
                    who.getSex() == null ? "—" : who.getSex().getLabel(), who.getStudentNo(),
                    r.getCreatedAt().format(WHEN), matches));
        }
        return out;
    }

    @Transactional
    public void approve(Long actorId, Long requestId, Long matchStudentId) {
        JoinRequest req = joins.findById(requestId).orElseThrow(() -> new NoSuchElementException("No request " + requestId));
        sectionService.manageable(actorId, req.getSectionId());
        if (req.getStatus() != JoinStatus.PENDING) {
            throw new IllegalArgumentException("This request was already handled.");
        }
        Student me = students.findById(req.getStudentId()).orElseThrow(() -> new NoSuchElementException("No student"));
        if (me.getSectionId() != null) {
            throw new IllegalArgumentException("This student already belongs to a section.");
        }

        if (matchStudentId == null) {
            me.setSectionId(req.getSectionId());
            req.decide(JoinStatus.APPROVED, actorId, LocalDateTime.now(zone));
            return;
        }

        Student entry = students.findById(matchStudentId).orElseThrow(() -> new NoSuchElementException("No entry"));
        if (!req.getSectionId().equals(entry.getSectionId()) || entry.getUserId() != null) {
            throw new IllegalArgumentException("That list entry can't be used.");
        }
        Long account = me.getUserId();
        me.setUserId(null);
        students.saveAndFlush(me);
        entry.setUserId(account);
        if (entry.getSex() == null) {
            entry.setSex(me.getSex());
        }
        if (entry.getStudentNo() == null) {
            entry.setStudentNo(me.getStudentNo());
        }
        students.saveAndFlush(entry);
        joins.deleteByStudentId(me.getId());
        students.delete(me);
    }

    @Transactional
    public void reject(Long actorId, Long requestId) {
        JoinRequest req = joins.findById(requestId).orElseThrow(() -> new NoSuchElementException("No request " + requestId));
        sectionService.manageable(actorId, req.getSectionId());
        if (req.getStatus() == JoinStatus.PENDING) {
            req.decide(JoinStatus.REJECTED, actorId, LocalDateTime.now(zone));
        }
    }

    private static boolean sameName(Student a, Student b) {
        return norm(a.getLastName()).equals(norm(b.getLastName()))
                && norm(a.getFirstName()).equals(norm(b.getFirstName()));
    }

    static String norm(String s) {
        if (s == null) {
            return "";
        }
        String d = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return d.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
