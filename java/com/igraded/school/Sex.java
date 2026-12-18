package com.igraded.school;

public enum Sex {
    MALE("Male", "Boys"),
    FEMALE("Female", "Girls");

    private final String label;
    private final String groupLabel;

    Sex(String label, String groupLabel) {
        this.label = label;
        this.groupLabel = groupLabel;
    }

    public String getLabel() { return label; }
    public String getGroupLabel() { return groupLabel; }
}
