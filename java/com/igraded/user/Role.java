package com.igraded.user;

public enum Role {
    TEACHER("Teacher"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin"),
    STUDENT("Student");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
