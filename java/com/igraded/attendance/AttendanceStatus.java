package com.igraded.attendance;

public enum AttendanceStatus {
    PRESENT("Present", "present"),
    LATE("Late", "late"),
    ABSENT("Absent", "absent"),
    EXCUSED("Excused", "excused");

    private final String label;
    private final String css;

    AttendanceStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() { return label; }

    public String getCss() { return css; }
}
