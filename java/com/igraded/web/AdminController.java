package com.igraded.web;

import java.util.NoSuchElementException;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.igraded.department.DepartmentService;
import com.igraded.security.AppUserDetails;
import com.igraded.user.Role;
import com.igraded.user.UserService;

@Controller
public class AdminController {

    private final UserService users;
    private final DepartmentService departments;

    public AdminController(UserService users, DepartmentService departments) {
        this.users = users;
        this.departments = departments;
    }

    @GetMapping("/superadmin/users")
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("active", "users");
        model.addAttribute("users", users.rows());
        // Student accounts are never created or changed from here
        model.addAttribute("roles", java.util.Arrays.stream(Role.values()).filter(r -> r != Role.STUDENT).toList());
        model.addAttribute("departments", departments.all());
        model.addAttribute("canEdit", me.getRole() == Role.SUPER_ADMIN);
        model.addAttribute("meId", me.getId());
        return "admin-users";
    }

    @PostMapping("/superadmin/users/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam Role role,
                             @AuthenticationPrincipal AppUserDetails me,
                             RedirectAttributes redirect) {
        if (id.equals(me.getId())) {
            // Stops the last Super Admin from demoting themselves and locking everyone out
            redirect.addFlashAttribute("error", "You can't change your own role.");
        } else {
            try {
                users.changeRole(id, role);
                redirect.addFlashAttribute("message",
                        "Role updated. The page access changes the next time that person logs in.");
            } catch (NoSuchElementException e) {
                redirect.addFlashAttribute("error", "That user no longer exists.");
            } catch (IllegalArgumentException e) {
                redirect.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/superadmin/users";
    }

    @GetMapping("/admin/teachers")
    public String pendingTeachers(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("active", "approvals");
        model.addAttribute("teachers", users.pendingTeachers(me.getId()));
        return "admin-teachers";
    }

    @PostMapping("/admin/teachers/{id}/approve")
    public String approveTeacher(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                 RedirectAttributes redirect) {
        try {
            users.approveTeacher(me.getId(), id);
            redirect.addFlashAttribute("message", "Teacher approved. They can log in now.");
        } catch (NoSuchElementException e) {
            redirect.addFlashAttribute("error", "That account no longer exists.");
        }
        return "redirect:/admin/teachers";
    }

    @PostMapping("/admin/teachers/{id}/reject")
    public String rejectTeacher(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                                RedirectAttributes redirect) {
        try {
            users.rejectTeacher(me.getId(), id);
            redirect.addFlashAttribute("message", "Request removed.");
        } catch (NoSuchElementException e) {
            redirect.addFlashAttribute("error", "That account no longer exists.");
        }
        return "redirect:/admin/teachers";
    }

    @PostMapping("/superadmin/users/{id}/department")
    public String changeDepartment(@PathVariable Long id,
                                   @RequestParam(required = false) Long departmentId,
                                   RedirectAttributes redirect) {
        try {
            users.changeDepartment(id, departmentId);
            redirect.addFlashAttribute("message", "Department updated.");
        } catch (NoSuchElementException e) {
            redirect.addFlashAttribute("error", "That user or department no longer exists.");
        }
        return "redirect:/superadmin/users";
    }
}
