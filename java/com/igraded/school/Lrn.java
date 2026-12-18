package com.igraded.school;

public final class Lrn {

    private Lrn() {
    }

    public static String clean(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.replaceAll("[\\s-]", "");
        return s.isEmpty() ? null : s;
    }

    public static boolean isValid(String lrn) {
        if (lrn == null || lrn.length() != 12) {
            return false;
        }
        for (int i = 0; i < lrn.length(); i++) {
            if (lrn.charAt(i) < '0' || lrn.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }
}
