package io.github.mohsenbernaoui.residence.housing;

public enum RoomType {
    SINGLE(1), DOUBLE(2), TRIPLE(3);

    public final int beds;

    RoomType(int beds) {
        this.beds = beds;
    }
}
