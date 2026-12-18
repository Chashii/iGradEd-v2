package com.igraded.attendance;

public record Counts(long present, long late, long absent, long excused) {

    public static final Counts NONE = new Counts(0, 0, 0, 0);

    public long total() {
        return present + late + absent + excused;
    }

    public Counts plus(Counts o) {
        return new Counts(present + o.present, late + o.late, absent + o.absent, excused + o.excused);
    }

    public String rateText() {
        long counted = present + late + absent;
        if (counted == 0) {
            return "—";
        }
        return Math.round(100.0 * (present + late) / counted) + "%";
    }
}
