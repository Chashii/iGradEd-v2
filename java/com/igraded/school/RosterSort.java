package com.igraded.school;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public enum RosterSort {
    GROUPED("Boys, then girls (A–Z)"),
    ALPHA("Everyone A–Z"),
    ALPHA_DESC("Everyone Z–A"),
    BOYS("Boys only (A–Z)"),
    GIRLS("Girls only (A–Z)");

    private final String label;

    RosterSort(String label) { this.label = label; }

    public String getLabel() { return label; }

    public static RosterSort parse(String value) {
        if (value == null) {
            return GROUPED;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return GROUPED;
        }
    }

    public <T extends Nameable> List<T> apply(List<T> people) {
        Collator collator = Collator.getInstance(Locale.ENGLISH);
        collator.setStrength(Collator.PRIMARY);

        Comparator<Nameable> byName = (a, b) -> {
            int c = collator.compare(nz(a.lastName()), nz(b.lastName()));
            return c != 0 ? c : collator.compare(nz(a.firstName()), nz(b.firstName()));
        };

        List<T> out = new ArrayList<>();
        for (T p : people) {
            if (this == BOYS && p.sex() != Sex.MALE) {
                continue;
            }
            if (this == GIRLS && p.sex() != Sex.FEMALE) {
                continue;
            }
            out.add(p);
        }

        switch (this) {
            case ALPHA_DESC -> out.sort(byName.reversed());
            case GROUPED -> out.sort(Comparator.<Nameable>comparingInt(p -> groupOrder(p.sex())).thenComparing(byName));
            default -> out.sort(byName);
        }
        return out;
    }

    private static int groupOrder(Sex sex) {
        if (sex == Sex.MALE) {
            return 0;
        }
        return sex == Sex.FEMALE ? 1 : 2;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
