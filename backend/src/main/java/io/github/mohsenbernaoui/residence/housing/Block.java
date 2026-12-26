package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Block {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Residence residence;
    private String name;
    private int capacity;

    protected Block() {
    }

    public Block(Residence residence, String name, int capacity) {
        this.residence = residence;
        change(name, capacity);
    }

    final void change(String name, int capacity) {
        this.name = name.strip();
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public Residence getResidence() {
        return residence;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }
}
