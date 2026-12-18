package com.igraded.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.igraded.attendance.AttendanceService;
import com.igraded.attendance.AttendanceStatus;
import com.igraded.attendance.ClassService;
import com.igraded.school.RosterSort;
import com.igraded.security.AppUserDetails;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class AttendanceController {

    private final AttendanceService attendance;
    private final ClassService classes;
    private final PublicUrl publicUrl;
    private final QrService qr;

    public AttendanceController(AttendanceService attendance, ClassService classes, PublicUrl publicUrl, QrService qr) {
        this.attendance = attendance;
        this.classes = classes;
        this.publicUrl = publicUrl;
        this.qr = qr;
    }

    @GetMapping("/attendance")
    public String myClasses(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("active", "attendance");
        model.addAttribute("cards", classes.myClasses(me.getId()));
        model.addAttribute("sections", classes.allSections(me.getId()));
        return "attendance";
    }

    @PostMapping("/attendance/classes")
    public String addClass(@AuthenticationPrincipal AppUserDetails me, @RequestParam Long sectionId,
                           @RequestParam String subject, RedirectAttributes redirect) {
        try {
            classes.add(me.getId(), sectionId, subject);
            redirect.addFlashAttribute("message", "Class added.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/attendance";
    }

    @PostMapping("/attendance/classes/{id}/delete")
    public String deleteClass(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                              RedirectAttributes redirect) {
        classes.delete(me.getId(), id);
        redirect.addFlashAttribute("message", "Class deleted, with its attendance records.");
        return "redirect:/attendance";
    }

    @GetMapping("/classes/{id}")
    public String classPage(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, Model model) {
        AttendanceService.ClassPage page = attendance.classPage(me.getId(), id);
        model.addAttribute("active", "attendance");
        model.addAttribute("page", page);
        return "class";
    }

    @PostMapping("/classes/{id}/open")
    public String open(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                       @RequestParam(defaultValue = "10") int lateAfter, RedirectAttributes redirect) {
        try {
            Long sessionId = attendance.open(me.getId(), id, lateAfter);
            return "redirect:/attendance/sessions/" + sessionId;
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/classes/" + id;
        }
    }

    @GetMapping("/attendance/sessions/{id}")
    public String session(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                          @RequestParam(required = false) String sort, HttpServletRequest request, Model model) {
        fillSession(me, id, sort, model);
        model.addAttribute("localOnly", PublicUrl.isLocalOnly(publicUrl.base(request)));
        return "session";
    }

    @GetMapping("/attendance/sessions/{id}/roster")
    public String roster(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                         @RequestParam(required = false) String sort, Model model) {
        fillSession(me, id, sort, model);
        return "session :: roster";
    }

    @GetMapping("/attendance/sessions/{id}/qr.svg")
    public ResponseEntity<String> qrImage(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                          HttpServletRequest request) {
        try {
            return SvgResponse.of(qr.svg(attendance.scanUrl(me.getId(), id, publicUrl.base(request))));
        } catch (IllegalStateException closed) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/attendance/sessions/{id}/close")
    public String close(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, RedirectAttributes redirect) {
        attendance.close(me.getId(), id);
        redirect.addFlashAttribute("message", "Attendance closed. Students not scanned stay marked absent.");
        return "redirect:/attendance/sessions/" + id + "?closed";
    }

    @PostMapping("/attendance/sessions/{id}/students/{studentId}")
    public String setStatus(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                            @PathVariable Long studentId, @RequestParam AttendanceStatus status,
                            @RequestParam(required = false) String reason,
                            @RequestParam(required = false) String sort, RedirectAttributes redirect) {
        try {
            attendance.setStatus(me.getId(), id, studentId, status, reason);
            redirect.addFlashAttribute("message", "Record updated.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/attendance/sessions/" + id + (sort == null || sort.isBlank() ? "" : "?sort=" + RosterSort.parse(sort).name());
    }

    private void fillSession(AppUserDetails me, Long id, String sort, Model model) {
        AttendanceService.SessionView view = attendance.view(me.getId(), id, RosterSort.parse(sort));
        model.addAttribute("active", "attendance");
        model.addAttribute("view", view);
        model.addAttribute("sorts", RosterSort.values());
        model.addAttribute("sortName", view.sort().name());
        model.addAttribute("statuses", AttendanceStatus.values());
    }
}
