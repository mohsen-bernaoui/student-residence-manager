package io.github.mohsenbernaoui.residence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mohsenbernaoui.residence.reservation.AcademicYear;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CapacityTest extends ApiTest {

    @Test
    void blocksFitInTheirResidenceAndBedsInTheirBlock() throws Exception {
        long residence = create("/api/residences", "{\"name\":\"%s\",\"capacity\":10}".formatted(unique("Small")));
        long block = create("/api/residences/" + residence + "/blocks", "{\"name\":\"A\",\"capacity\":6}");

        send(post("/api/residences/{id}/blocks", residence), admin(), "{\"name\":\"B\",\"capacity\":5}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("Only 4 beds are left")));

        room(block, 1, "TRIPLE");
        room(block, 2, "DOUBLE");
        send(post("/api/blocks/{id}/rooms", block), admin(), "{\"number\":3,\"type\":\"DOUBLE\"}")
                .andExpect(status().isConflict());
        send(put("/api/blocks/{id}", block), admin(), "{\"name\":\"A\",\"capacity\":4}")
                .andExpect(status().isConflict());
        send(put("/api/residences/{id}", residence), admin(), "{\"name\":\"%s\",\"capacity\":5}".formatted(unique("R")))
                .andExpect(status().isConflict());
    }

    @Test
    void aRoomCannotShrinkOrVanishUnderItsStudents() throws Exception {
        long room = room(block(10, 6), 1, "DOUBLE");
        Long first = student();
        Long second = student();
        send(post("/api/reservations"), as(first), "{\"roomId\":" + room + "}").andExpect(status().isCreated());
        send(post("/api/reservations"), as(second), "{\"roomId\":" + room + "}").andExpect(status().isCreated());

        send(put("/api/rooms/{id}", room), admin(), "{\"number\":1,\"type\":\"SINGLE\"}")
                .andExpect(status().isConflict());
        send(delete("/api/rooms/{id}", room), admin(), "").andExpect(status().isConflict());
    }

    @Test
    void somethingWithContentsCannotBeDeleted() throws Exception {
        long residence = create("/api/residences", "{\"name\":\"%s\",\"capacity\":10}".formatted(unique("Full")));
        create("/api/residences/" + residence + "/blocks", "{\"name\":\"A\",\"capacity\":6}");

        send(delete("/api/residences/{id}", residence), admin(), "").andExpect(status().isConflict());
    }

    @Test
    void aUniversityHasOneResidence() throws Exception {
        long university = create("/api/universities", "{\"name\":\"%s\",\"city\":\"Tunis\"}".formatted(unique("U")));
        String house = "{\"name\":\"%s\",\"capacity\":10,\"universityId\":" + university + "}";

        send(post("/api/residences"), admin(), house.formatted(unique("One"))).andExpect(status().isCreated());
        send(post("/api/residences"), admin(), house.formatted(unique("Two"))).andExpect(status().isConflict());
    }

    @Test
    void roomsComeUpForCleaningAfterThreeDays() throws Exception {
        long room = room(block(10, 6), 9, "SINGLE");

        mvc.perform(get("/api/cleaning").with(admin()))
                .andExpect(jsonPath("$[?(@.roomId == " + room + ")]").isEmpty());
        send(post("/api/rooms/{id}/cleaned", room), admin(), "").andExpect(status().isNoContent());
    }

    @Test
    void bookingsOpenForTheComingYearFromJune() {
        assertThat(AcademicYear.openOn(LocalDate.of(2026, 5, 31))).isEqualTo("2025-2026");
        assertThat(AcademicYear.openOn(LocalDate.of(2026, 6, 1))).isEqualTo("2026-2027");
        assertThat(AcademicYear.openOn(LocalDate.of(2027, 1, 15))).isEqualTo("2026-2027");
    }
}
