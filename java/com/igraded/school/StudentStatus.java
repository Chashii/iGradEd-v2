package com.igraded.school;

public enum StudentStatus {
    ACTIVE("Active"),
    TRANSFERRED("Transferred"),
    DROPPED("Dropped");

    private final String label;

    StudentStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
