package com.igraded.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.igraded.attendance.ClassService;
import com.igraded.attendance.PieChart;
import com.igraded.school.JoinService;
import com.igraded.school.RosterService;
import com.igraded.school.RosterSort;
import com.igraded.school.Section;
import com.igraded.school.SectionService;
import com.igraded.school.Student;
import com.igraded.school.StudentForm;
import com.igraded.security.AppUserDetails;
import com.igraded.security.Permissions;

import jakarta.servlet.http.HttpServletRequest;

@Controller
@RequestMapping("/masterlist")
public class MasterListController {

    private static final LocalDate LONG_AGO = LocalDate.of(2000, 1, 1);

    private final SectionService sections;
    private final RosterService roster;
    private final JoinService joins;
    private final ClassService classes;
    private final PublicUrl publicUrl;
    private final QrService qr;
    private final ZoneId zone;

    public MasterListController(SectionService sections, RosterService roster, JoinService joins,
                                ClassService classes, PublicUrl publicUrl, QrService qr,
                                @Value("${igraded.timezone:Asia/Manila}") String timezone) {
        this.sections = sections;
        this.roster = roster;
        this.joins = joins;
        this.classes = classes;
        this.publicUrl = publicUrl;
        this.qr = qr;
        this.zone = ZoneId.of(timezone);
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("active", "masterlist");
        model.addAttribute("cards", sections.cards(me.getId()));
        boolean canCreate = Permissions.canCreateSection(me.getRole());
        model.addAttribute("canCreate", canCreate);
        if (canCreate) {
            model.addAttribute("advisers", sections.adviserChoices(me.getId()));
            model.addAttribute("suggestedYear", suggestSchoolYear(LocalDate.now(zone)));
        }
        return "masterlist";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AppUserDetails me,
                         @RequestParam String name, @RequestParam String gradeLevel,
                         @RequestParam String schoolYear, @RequestParam(required = false) Long adviserId,
                         RedirectAttributes redirect) {
        try {
            Section s = sections.create(me.getId(), name, gradeLevel, schoolYear, adviserId);
            redirect.addFlashAttribute("message", "Section created.");
            return "redirect:/masterlist/" + s.getId();
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/masterlist";
        }
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                         @RequestParam(required = false) String sort,
                         @RequestParam(defaultValue = "false") boolean inactive,
                         HttpServletRequest request, Model model) {
        SectionService.Access access = sections.viewable(me.getId(), id);
        Section section = access.section();

        RosterService.RosterView view = roster.roster(me.getId(), id, RosterSort.parse(sort), null,
                LONG_AGO, LocalDate.now(zone), inactive);

        model.addAttribute("active", "masterlist");
        model.addAttribute("view", view);
        model.addAttribute("section", section);
        model.addAttribute("canManage", access.canManage());
        model.addAttribute("sorts", RosterSort.values());
        model.addAttribute("sortName", view.sort().name());
        model.addAttribute("showInactive", inactive);
        model.addAttribute("adviserName", sections.adviserName(section));
        model.addAttribute("classes", classes.classesOfSection(me.getId(), id));

        if (access.canManage()) {
            String base = publicUrl.base(request);
            model.addAttribute("joinOpen", section.isJoinOpen(java.time.LocalDateTime.now(zone)));
            model.addAttribute("joinCode", section.getJoinCode());
            model.addAttribute("joinExpires", section.getJoinExpiresAt());
            model.addAttribute("joinUrl", base + "/join/" + section.getJoinCode());
            model.addAttribute("localOnly", PublicUrl.isLocalOnly(base));
            model.addAttribute("pending", joins.pending(me.getId(), id));
            // Attendance donut: the whole section's totals; the centre shows the attendance rate
            model.addAttribute("pie", PieChart.of(view.totals().present(), view.totals().late(),
                    view.totals().absent(), view.totals().excused()));
            model.addAttribute("rateText", view.totals().rateText());
        }
        if (Permissions.isStaff(me.getRole())) {
            model.addAttribute("advisers", sections.adviserChoices(me.getId()));
        }
        return "section-detail";
    }

    @GetMapping("/{id}/join-qr.svg")
    public ResponseEntity<String> joinQr(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                         HttpServletRequest request) {
        Section s = sections.manageable(me.getId(), id);
        if (!s.isJoinOpen(java.time.LocalDateTime.now(zone))) {
            return ResponseEntity.notFound().build();
        }
        return SvgResponse.of(qr.svg(publicUrl.base(request) + "/join/" + s.getJoinCode()));
    }

    @PostMapping("/{id}/join/new")
    public String newCode(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, RedirectAttributes redirect) {
        sections.newJoinCode(me.getId(), id);
        redirect.addFlashAttribute("message", "New join QR made. The old one no longer works.");
        return "redirect:/masterlist/" + id;
    }

    @PostMapping("/{id}/join/off")
    public String turnOff(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, RedirectAttributes redirect) {
        sections.turnOffJoining(me.getId(), id);
        redirect.addFlashAttribute("message", "Joining is turned off.");
        return "redirect:/masterlist/" + id;
    }

    @PostMapping("/{id}/adviser")
    public String adviser(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                          @RequestParam(required = false) Long adviserId, RedirectAttributes redirect) {
        try {
            sections.setAdviser(me.getId(), id, adviserId);
            redirect.addFlashAttribute("message", "Adviser updated.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/masterlist/" + id;
    }

    @PostMapping("/{id}/students")
    public String addStudent(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                             @ModelAttribute StudentForm form, RedirectAttributes redirect) {
        try {
            Student s = roster.add(me.getId(), id, form);
            redirect.addFlashAttribute("message", s.getFullName() + " added.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/masterlist/" + id;
    }

    @PostMapping("/{id}/import")
    public String importStudents(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                 @RequestParam String list, RedirectAttributes redirect) {
        RosterService.ImportResult r = roster.importList(me.getId(), id, list);
        redirect.addFlashAttribute("message", r.added() == 1 ? "1 student added." : r.added() + " students added.");
        if (!r.problems().isEmpty()) {
            redirect.addFlashAttribute("problems", r.problems());
        }
        return "redirect:/masterlist/" + id;
    }

    @GetMapping("/students/{studentId}/edit")
    public String editForm(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long studentId, Model model) {
        Student s = roster.student(me.getId(), studentId);
        model.addAttribute("form", StudentForm.of(s));
        fillEdit(model, s);
        return "student-edit";
    }

    @PostMapping("/students/{studentId}")
    public String editSave(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long studentId,
                           @ModelAttribute("form") StudentForm form, Model model, RedirectAttributes redirect) {
        try {
            Student s = roster.update(me.getId(), studentId, form);
            redirect.addFlashAttribute("message", "Saved " + s.getFullName() + ".");
            return "redirect:/masterlist/" + s.getSectionId();
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            fillEdit(model, roster.student(me.getId(), studentId));
            return "student-edit";
        }
    }

    private void fillEdit(Model model, Student s) {
        model.addAttribute("active", "masterlist");
        model.addAttribute("student", s);
        model.addAttribute("statuses", com.igraded.school.StudentStatus.values());
        model.addAttribute("hasAccount", s.getUserId() != null);
    }

    @PostMapping("/join-requests/{requestId}/approve")
    public String approve(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long requestId,
                          @RequestParam Long sectionId, @RequestParam(required = false) Long matchId,
                          RedirectAttributes redirect) {
        try {
            joins.approve(me.getId(), requestId, matchId);
            redirect.addFlashAttribute("message", "Student approved.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/masterlist/" + sectionId;
    }

    @PostMapping("/join-requests/{requestId}/reject")
    public String reject(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long requestId,
                         @RequestParam Long sectionId, RedirectAttributes redirect) {
        joins.reject(me.getId(), requestId);
        redirect.addFlashAttribute("message", "Request declined.");
        return "redirect:/masterlist/" + sectionId;
    }

    @PostMapping("/{id}/classes")
    public String addClass(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                           @RequestParam String subject, RedirectAttributes redirect) {
        try {
            classes.add(me.getId(), id, subject);
            redirect.addFlashAttribute("message", "Class added. Find it under Attendance.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/masterlist/" + id;
    }

    @GetMapping("/{id}/attendance")
    public String report(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                         @RequestParam(name = "class", required = false) Long classId,
                         @RequestParam(defaultValue = "all") String range,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         @RequestParam(required = false) String sort,
                         @RequestParam(defaultValue = "false") boolean inactive,
                         Model model) {
        SectionService.Access access = sections.viewable(me.getId(), id);
        LocalDate today = LocalDate.now(zone);

        LocalDate start;
        LocalDate end = today;
        switch (range.toLowerCase(Locale.ROOT)) {
            case "week" -> start = today.with(DayOfWeek.MONDAY);
            case "month" -> start = today.withDayOfMonth(1);
            case "custom" -> {
                start = from == null ? LONG_AGO : from;
                end = to == null ? today : to;
            }
            default -> {
                range = "all";
                start = LONG_AGO;
            }
        }
        if (end.isBefore(start)) {
            end = start;
        }

        List<ClassService.SectionClass> allowed = classes.classesOfSection(me.getId(), id).stream()
                .filter(c -> access.canManage() || c.canRun()).toList();
        Long chosen = classId;
        boolean valid = chosen == null ? access.canManage() : allowed.stream().anyMatch(c -> c.id().equals(classId));
        if (!valid) {
            chosen = allowed.isEmpty() ? null : allowed.get(0).id();
            if (allowed.isEmpty() && !access.canManage()) {
                throw new org.springframework.security.access.AccessDeniedException("No class in this section");
            }
        }

        RosterService.RosterView view = roster.roster(me.getId(), id, RosterSort.parse(sort), chosen, start, end, inactive);
        PieChart pie = PieChart.of(view.totals().present(), view.totals().late(), view.totals().absent(), view.totals().excused());

        model.addAttribute("active", "masterlist");
        model.addAttribute("view", view);
        model.addAttribute("section", access.section());
        model.addAttribute("pie", pie);
        model.addAttribute("classes", allowed);
        model.addAttribute("classId", chosen);
        model.addAttribute("range", range);
        model.addAttribute("from", start.equals(LONG_AGO) ? null : start);
        model.addAttribute("to", end);
        model.addAttribute("sorts", RosterSort.values());
        model.addAttribute("sortName", view.sort().name());
        model.addAttribute("showInactive", inactive);
        return "section-report";
    }

    static String suggestSchoolYear(LocalDate today) {
        int y = today.getMonthValue() >= 6 ? today.getYear() : today.getYear() - 1;
        return y + "-" + (y + 1);
    }
}
