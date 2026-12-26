package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** A building complex, at most one per university. Its capacity is the most beds its blocks may add up to. */
@Entity
public class Residence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private int capacity;
    @ManyToOne
    private University university;

    protected Residence() {
    }

    public Residence(String name, int capacity, University university) {
        change(name, capacity, university);
    }

    final void change(String name, int capacity, University university) {
        this.name = name.strip();
        this.capacity = capacity;
        this.university = university;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }

    public University getUniversity() {
        return university;
    }
}
