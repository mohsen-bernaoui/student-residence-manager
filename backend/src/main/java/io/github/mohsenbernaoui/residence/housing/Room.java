package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;

@Entity
public class Room {

    /** Every room is due for cleaning this many days after the last one. */
    public static final int CLEAN_EVERY_DAYS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Block block;
    // NUMBER is reserved in Oracle, so the column has a longer name.
    @Column(name = "room_number")
    private int number;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(10)")
    private RoomType type;
    private LocalDate lastCleanedOn;

    protected Room() {
    }

    public Room(Block block, int number, RoomType type, LocalDate cleanedOn) {
        this.block = block;
        this.lastCleanedOn = cleanedOn;
        change(number, type);
    }

    final void change(int number, RoomType type) {
        this.number = number;
        this.type = type;
    }

    void cleaned(LocalDate today) {
        this.lastCleanedOn = today;
    }

    public Long getId() {
        return id;
    }

    public Block getBlock() {
        return block;
    }

    public int getNumber() {
        return number;
    }

    public RoomType getType() {
        return type;
    }

    public LocalDate getLastCleanedOn() {
        return lastCleanedOn;
    }

    public LocalDate cleaningDueOn() {
        return lastCleanedOn.plusDays(CLEAN_EVERY_DAYS);
    }
}
