package io.github.mohsenbernaoui.residence.reservation;

import java.util.List;

public enum ReservationStatus {
    PENDING, CONFIRMED, REJECTED, CANCELLED;

    /** These hold a bed. */
    public static final List<ReservationStatus> ACTIVE = List.of(PENDING, CONFIRMED);
}
