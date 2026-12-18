package com.igraded.school;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igraded.user.AppUser;
import com.igraded.user.Role;
import com.igraded.user.UserService;

@Service
public class StudentAccountService {

    private final UserService users;
    private final StudentRepository students;

    public StudentAccountService(UserService users, StudentRepository students) {
        this.users = users;
        this.students = students;
    }

    public boolean schoolIdTaken(String schoolId) {
        return schoolId != null && !schoolId.isBlank() && students.existsByStudentNo(schoolId.trim());
    }

    @Transactional
    public Student register(String firstName, String middleName, String lastName, Sex sex,
                            String schoolId, String email, String rawPassword) {
        String first = firstName.trim();
        String last = lastName.trim();
        String middle = (middleName == null || middleName.isBlank()) ? null : middleName.trim();

        AppUser account = users.create(first + " " + last, email, rawPassword, Role.STUDENT, true);

        Student s = new Student(first, middle, last, sex);
        s.setUserId(account.getId());
        if (schoolId != null && !schoolId.isBlank()) {
            s.setStudentNo(schoolId.trim());
        }
        return students.save(s);
    }
}
