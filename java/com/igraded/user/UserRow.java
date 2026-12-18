package com.igraded.user;

import java.time.LocalDate;

public record UserRow(Long id, String fullName, String email, Role role,
                      Long departmentId, String departmentName, LocalDate createdOn) {
}
