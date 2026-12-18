package com.igraded.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.igraded.school.Sex;
import com.igraded.school.StudentAccountService;
import com.igraded.user.Role;
import com.igraded.user.UserService;

import jakarta.validation.Valid;

@Controller
public class AuthController {

    private final UserService users;
    private final StudentAccountService students;

    public AuthController(UserService users, StudentAccountService students) {
        this.users = users;
        this.students = students;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/signup")
    public String signupForm(Model model) {
        model.addAttribute("form", new SignupForm());
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute("form") SignupForm form, BindingResult result) {
        boolean student = "STUDENT".equals(form.getAccountType());
        boolean teacher = "TEACHER".equals(form.getAccountType());
        if (!student && !teacher) {
            result.rejectValue("accountType", "invalid", "Choose Student or Teacher");
        }

        if (student) {
            if (isBlank(form.getFirstName())) {
                result.rejectValue("firstName", "required", "Enter your first name");
            }
            if (isBlank(form.getLastName())) {
                result.rejectValue("lastName", "required", "Enter your last name");
            }
            if (parseSex(form.getSex()) == null) {
                result.rejectValue("sex", "required", "Choose Male or Female");
            }
            if (!result.hasFieldErrors("schoolId") && students.schoolIdTaken(form.getSchoolId())) {
                result.rejectValue("schoolId", "taken", "This school ID is already registered. Ask your adviser.");
            }
        } else if (teacher && isBlank(form.getFullName())) {
            result.rejectValue("fullName", "required", "Enter your full name");
        }

        if (!result.hasFieldErrors("password") && !result.hasFieldErrors("confirmPassword")
                && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Passwords do not match");
        }
        if (!result.hasFieldErrors("email") && users.emailTaken(form.getEmail())) {
            result.rejectValue("email", "taken", "An account with this email already exists");
        }
        if (result.hasErrors()) {
            return "signup";
        }

        try {
            if (student) {
                students.register(form.getFirstName(), form.getMiddleName(), form.getLastName(),
                        parseSex(form.getSex()), form.getSchoolId(), form.getEmail(), form.getPassword());
                return "redirect:/login?registered";
            }
            users.create(form.getFullName(), form.getEmail(), form.getPassword(), Role.TEACHER, false);
            return "redirect:/login?awaiting";
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("email", "taken", "An account with this email already exists");
            return "signup";
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static Sex parseSex(String s) {
        try {
            return s == null ? null : Sex.valueOf(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
