package io.github.mohsenbernaoui.residence.housing;

import java.time.LocalDate;
import java.util.List;

/** What the housing endpoints return. */
public final class Views {

    private Views() {
    }

    public record ResidenceSummary(Long id, String name, int capacity, Long universityId, String university,
            String city, int beds, int freeBeds) {
    }

    public record RoomView(Long id, int number, RoomType type, int beds, int free) {
    }

    public record BlockView(Long id, String name, int capacity, int beds, List<RoomView> rooms) {
    }

    public record ResidenceDetail(ResidenceSummary residence, String academicYear, List<BlockView> blocks) {
    }

    public record CleaningTask(Long roomId, int number, String block, String residence, LocalDate lastCleanedOn,
            LocalDate dueOn) {
    }
}
