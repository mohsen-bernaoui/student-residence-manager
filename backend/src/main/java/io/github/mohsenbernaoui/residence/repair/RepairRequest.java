package io.github.mohsenbernaoui.residence.repair;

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
import java.time.temporal.ChronoUnit;

@Entity
public class RepairRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Room room;
    @ManyToOne(optional = false)
    private Account student;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(12)")
    private RepairCategory category;
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(12)")
    private RepairStatus status;
    private String staffNote;
    private Instant createdAt;
    private Instant updatedAt;

    protected RepairRequest() {
    }

    public RepairRequest(Room room, Account student, RepairCategory category, String description, Instant now) {
        this.room = room;
        this.student = student;
        this.category = category;
        this.description = description.strip();
        this.status = RepairStatus.OPEN;
        this.createdAt = now.truncatedTo(ChronoUnit.MICROS);
        this.updatedAt = this.createdAt;
    }

    public void start(Instant now) {
        move(RepairStatus.IN_PROGRESS, status == RepairStatus.OPEN, now);
    }

    /** The note tells the resident what was done; a blank one keeps whatever was there. */
    public void finish(String note, Instant now) {
        move(RepairStatus.DONE, status != RepairStatus.DONE, now);
        if (note != null && !note.isBlank()) {
            staffNote = note.strip();
        }
    }

    private void move(RepairStatus next, boolean allowed, Instant now) {
        if (!allowed) {
            throw Problem.conflict("This request is already " + status.name().toLowerCase().replace('_', ' ') + ".");
        }
        status = next;
        updatedAt = now.truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() {
        return id;
    }

    public Room getRoom() {
        return room;
    }

    public Account getStudent() {
        return student;
    }

    public RepairCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public RepairStatus getStatus() {
        return status;
    }

    public String getStaffNote() {
        return staffNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
