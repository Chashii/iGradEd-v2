package com.igraded.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.igraded.attendance.AttendanceService;
import com.igraded.school.JoinService;
import com.igraded.school.Section;
import com.igraded.security.AppUserDetails;

@Controller
public class StudentPagesController {

    private final AttendanceService attendance;
    private final JoinService joins;

    public StudentPagesController(AttendanceService attendance, JoinService joins) {
        this.attendance = attendance;
        this.joins = joins;
    }

    @GetMapping("/me")
    public String me(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("active", "me");
        model.addAttribute("my", attendance.mine(me.getId()));
        return "me";
    }

    @PostMapping("/me/join")
    public String joinByCode(@RequestParam String code) {
        String clean = code == null ? "" : code.trim().replaceAll("[^A-Za-z0-9]", "");
        return clean.isEmpty() ? "redirect:/me" : "redirect:/join/" + clean;
    }

    @GetMapping("/join/{code}")
    public String joinPage(@PathVariable String code, Model model) {
        model.addAttribute("active", "me");
        model.addAttribute("code", code);
        joins.openSection(code).ifPresentOrElse(
                s -> model.addAttribute("sectionName", s.getDisplayName()),
                () -> model.addAttribute("error", "That join code is not valid, or joining is closed. Ask your adviser for a new QR."));
        return "join";
    }

    @PostMapping("/join/{code}")
    public String joinConfirm(@AuthenticationPrincipal AppUserDetails me, @PathVariable String code,
                              RedirectAttributes redirect) {
        try {
            Section s = joins.request(me.getId(), code);
            redirect.addFlashAttribute("message", "Request sent to the adviser of " + s.getDisplayName()
                    + ". You will be added once they approve it.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/me";
    }

    @GetMapping("/attend/{sessionId}")
    public String attendPage(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long sessionId,
                             @RequestParam(name = "t", required = false) String token, Model model) {
        model.addAttribute("active", "me");
        model.addAttribute("sessionId", sessionId);
        model.addAttribute("token", token == null ? "" : token);
        model.addAttribute("preview", attendance.preview(me.getId(), sessionId));
        return "attend";
    }

    @PostMapping("/attend/{sessionId}")
    public String attendConfirm(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long sessionId,
                                @RequestParam(name = "t", required = false) String token, Model model) {
        model.addAttribute("active", "me");
        try {
            model.addAttribute("result", attendance.scan(me.getId(), sessionId, token));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "attend";
    }
}
