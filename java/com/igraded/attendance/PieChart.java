package com.igraded.attendance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PieChart {

    public record Slice(String label, String css, long count, String percent) {
    }

    private final List<Slice> slices = new ArrayList<>();
    private final String gradient;
    private final long total;

    private PieChart(long present, long late, long absent, long excused) {
        this.total = present + late + absent + excused;
        long[] counts = {present, late, absent, excused};
        AttendanceStatus[] kinds = {AttendanceStatus.PRESENT, AttendanceStatus.LATE,
                AttendanceStatus.ABSENT, AttendanceStatus.EXCUSED};

        StringBuilder g = new StringBuilder("conic-gradient(");
        if (total == 0) {
            g.append("var(--border) 0% 100%");
        } else {
            long running = 0;
            boolean first = true;
            for (int i = 0; i < counts.length; i++) {
                double from = 100.0 * running / total;
                running += counts[i];
                double to = 100.0 * running / total;
                if (counts[i] > 0) {
                    if (!first) {
                        g.append(", ");
                    }
                    first = false;
                    g.append(String.format(Locale.ROOT, "var(--fill-%s) %.3f%% %.3f%%", kinds[i].getCss(), from, to));
                }
            }
        }
        g.append(")");
        this.gradient = g.toString();

        for (int i = 0; i < counts.length; i++) {
            String pct = total == 0 ? "0%" : String.format(Locale.ROOT, "%.1f%%", 100.0 * counts[i] / total);
            slices.add(new Slice(kinds[i].getLabel(), kinds[i].getCss(), counts[i], pct));
        }
    }

    public static PieChart of(long present, long late, long absent, long excused) {
        return new PieChart(present, late, absent, excused);
    }

    public List<Slice> getSlices() { return slices; }

    public String getStyle() { return "background:" + gradient; }

    public long getTotal() { return total; }
}
