package io.github.mohsenbernaoui.residence.reservation;

import java.time.LocalDate;

/** The year reservations are open for. From June on, that is the year starting this autumn. */
public final class AcademicYear {

    private AcademicYear() {
    }

    public static String openOn(LocalDate day) {
        int start = day.getMonthValue() >= 6 ? day.getYear() : day.getYear() - 1;
        return start + "-" + (start + 1);
    }

    public static String open() {
        return openOn(LocalDate.now());
    }
}
