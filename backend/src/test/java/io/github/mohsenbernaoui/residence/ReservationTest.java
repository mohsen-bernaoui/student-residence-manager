package io.github.mohsenbernaoui.residence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class ReservationTest extends ApiTest {

    private int reserve(Long student, long room) throws Exception {
        return send(post("/api/reservations"), as(student), "{\"roomId\":" + room + "}")
                .andReturn().getResponse().getStatus();
    }

    /** Sends every request at the same moment and returns the status codes. */
    private List<Integer> together(List<Long> students, List<Long> rooms) throws Exception {
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(students.size());
        try {
            List<Future<Integer>> pending = new ArrayList<>();
            for (int i = 0; i < students.size(); i++) {
                Long student = students.get(i);
                long room = rooms.get(i);
                pending.add(pool.submit(() -> {
                    go.await();
                    return reserve(student, room);
                }));
            }
            go.countDown();
            List<Integer> codes = new ArrayList<>();
            for (Future<Integer> result : pending) {
                codes.add(result.get());
            }
            return codes;
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void aRoomIsNeverOversoldWhenEveryoneAsksAtOnce() throws Exception {
        long room = room(block(10, 6), 1, "TRIPLE");
        List<Long> students = new ArrayList<>();
        List<Long> rooms = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            students.add(student());
            rooms.add(room);
        }

        List<Integer> codes = together(students, rooms);

        assertThat(codes).filteredOn(code -> code == 201).hasSize(3);
        assertThat(codes).filteredOn(code -> code == 409).hasSize(7);
    }

    @Test
    void oneStudentHoldsOneBedEvenWhenAskingTwiceAtOnce() throws Exception {
        long block = block(20, 12);
        long first = room(block, 1, "DOUBLE");
        long second = room(block, 2, "DOUBLE");
        Long student = student();

        List<Integer> codes = together(List.of(student, student, student), List.of(first, second, first));

        assertThat(codes).filteredOn(code -> code == 201).hasSize(1);
    }

    @Test
    void cancellingFreesTheBedAndOnlyItsOwnerMayDoIt() throws Exception {
        long room = room(block(10, 6), 1, "SINGLE");
        Long owner = student();
        Long other = student();
        String body = send(post("/api/reservations"), as(owner), "{\"roomId\":" + room + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        assertThat(reserve(other, room)).isEqualTo(409);

        send(post("/api/reservations/{id}/cancel", id), as(other), "").andExpect(status().isNotFound());
        send(post("/api/reservations/{id}/confirm", id), as(owner), "").andExpect(status().isForbidden());
        send(post("/api/reservations/{id}/confirm", id), admin(), "")
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        send(post("/api/reservations/{id}/reject", id), admin(), "").andExpect(status().isConflict());
        send(post("/api/reservations/{id}/cancel", id), as(owner), "")
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(reserve(other, room)).isEqualTo(201);
        mvc.perform(get("/api/reservations/mine").with(as(owner))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void onlyAdminsSeeEveryoneAndChangeTheBuildings() throws Exception {
        Long student = student();

        mvc.perform(get("/api/residences")).andExpect(status().isOk());
        mvc.perform(get("/api/reservations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reservations").with(as(student))).andExpect(status().isForbidden());
        mvc.perform(get("/api/cleaning").with(as(student))).andExpect(status().isForbidden());
        send(post("/api/residences"), as(student), "{\"name\":\"Mine\",\"capacity\":1}")
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/reservations").with(admin())).andExpect(status().isOk());
    }
}
