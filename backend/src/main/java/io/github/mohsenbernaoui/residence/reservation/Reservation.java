package io.github.mohsenbernaoui.residence.reservation;

import io.github.mohsenbernaoui.residence.auth.Account;
import io.github.mohsenbernaoui.residence.config.Problem;
import io.github.mohsenbernaoui.residence.housing.Room;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Account student;
    @ManyToOne(optional = false)
    private Room room;
    private String academicYear;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(10)")
    private ReservationStatus status;
    private Instant createdAt;

    protected Reservation() {
    }

    public Reservation(Account student, Room room, String academicYear, Instant now) {
        this.student = student;
        this.room = room;
        this.academicYear = academicYear;
        this.status = ReservationStatus.PENDING;
        this.createdAt = now;
    }

    public void confirm() {
        move(ReservationStatus.CONFIRMED, status == ReservationStatus.PENDING);
    }

    public void reject() {
        move(ReservationStatus.REJECTED, status == ReservationStatus.PENDING);
    }

    public void cancel() {
        move(ReservationStatus.CANCELLED, ReservationStatus.ACTIVE.contains(status));
    }

    private void move(ReservationStatus next, boolean allowed) {
        if (!allowed) {
            throw Problem.conflict("This reservation is already " + status.name().toLowerCase() + ".");
        }
        status = next;
    }

    public Long getId() {
        return id;
    }

    public Account getStudent() {
        return student;
    }

    public Room getRoom() {
        return room;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
