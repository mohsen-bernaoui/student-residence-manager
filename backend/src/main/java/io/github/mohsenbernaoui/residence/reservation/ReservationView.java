package io.github.mohsenbernaoui.residence.reservation;

import java.time.Instant;

public record ReservationView(Long id, String student, String email, String residence, String block, int room,
        String academicYear, ReservationStatus status, Instant createdAt) {

    static ReservationView of(Reservation reservation) {
        var room = reservation.getRoom();
        return new ReservationView(reservation.getId(), reservation.getStudent().getName(),
                reservation.getStudent().getEmail(), room.getBlock().getResidence().getName(),
                room.getBlock().getName(), room.getNumber(), reservation.getAcademicYear(), reservation.getStatus(),
                reservation.getCreatedAt());
    }
}
