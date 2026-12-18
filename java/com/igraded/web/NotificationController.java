package com.igraded.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.igraded.notify.NotificationService;
import com.igraded.security.AppUserDetails;

@Controller
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/notifications")
    public String page(@AuthenticationPrincipal AppUserDetails me, Model model) {
        fill(me, model);
        model.addAttribute("active", "notifications");
        return "notifications";
    }

    @GetMapping("/notifications/panel")
    public String panel(@AuthenticationPrincipal AppUserDetails me, Model model) {
        fill(me, model);
        return "fragments/notify :: panel";
    }

    @GetMapping("/notifications/count")
    @ResponseBody
    public Map<String, Integer> count(@AuthenticationPrincipal AppUserDetails me) {
        return Map.of("unread", notifications.unreadCount(me.getId()));
    }

    @PostMapping("/notifications/seen")
    public ResponseEntity<Void> seen(@AuthenticationPrincipal AppUserDetails me, @RequestParam long asOf) {
        notifications.markSeen(me.getId(), asOf);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/read")
    public String read(@AuthenticationPrincipal AppUserDetails me, @RequestParam long asOf) {
        notifications.markSeen(me.getId(), asOf);
        return "redirect:/notifications";
    }

    private void fill(AppUserDetails me, Model model) {
        NotificationService.Result result = notifications.forUser(me.getId());
        model.addAttribute("items", result.items());
        model.addAttribute("unread", result.unread());
        model.addAttribute("asOf", result.asOf());
    }
}
