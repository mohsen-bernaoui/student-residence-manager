package io.github.mohsenbernaoui.residence;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class RepairTest extends ApiTest {

    private static final String LEAK = "{\"category\":\"PLUMBING\",\"description\":\"The tap leaks.\"}";

    private ResultActions report(Long student, String body) throws Exception {
        return send(post("/api/repairs"), as(student), body);
    }

    private int reserve(Long student, long room) throws Exception {
        String body = send(post("/api/reservations"), as(student), "{\"roomId\":" + room + "}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private Long resident() throws Exception {
        Long student = student();
        int id = reserve(student, room(block(10, 6), 7, "DOUBLE"));
        send(post("/api/reservations/{id}/confirm", id), admin(), "").andExpect(status().isOk());
        return student;
    }

    private static int id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void onlyAResidentWithAConfirmedRoomCanReportAndItIsFiledForThatRoom() throws Exception {
        Long student = student();
        report(student, LEAK).andExpect(status().isConflict());
        int reservation = reserve(student, room(block(10, 6), 7, "DOUBLE"));
        report(student, LEAK).andExpect(status().isConflict());

        send(post("/api/reservations/{id}/confirm", reservation), admin(), "").andExpect(status().isOk());

        report(student, LEAK).andExpect(status().isCreated())
                .andExpect(jsonPath("$.room").value(7))
                .andExpect(jsonPath("$.status").value("OPEN"));
        report(student, "{\"category\":\"PLUMBING\",\"description\":\"  \"}").andExpect(status().isBadRequest());
        report(student, "{\"description\":\"No category\"}").andExpect(status().isBadRequest());
    }

    @Test
    void residentsSeeOnlyTheirOwnAndOnlyStaffMoveThemForward() throws Exception {
        Long owner = resident();
        Long other = resident();
        int repair = id(report(owner, LEAK));

        send(get("/api/repairs/mine"), as(other), "").andExpect(jsonPath("$.length()").value(0));
        send(get("/api/repairs"), as(owner), "").andExpect(status().isForbidden());
        send(post("/api/repairs/{id}/finish", repair), as(owner), "{}").andExpect(status().isForbidden());

        send(post("/api/repairs/{id}/start", repair), admin(), "").andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        send(post("/api/repairs/{id}/start", repair), admin(), "").andExpect(status().isConflict());
        send(post("/api/repairs/{id}/finish", repair), admin(), "{\"note\":\"Washer replaced.\"}")
                .andExpect(jsonPath("$.status").value("DONE"));
        send(post("/api/repairs/{id}/finish", repair), admin(), "{}").andExpect(status().isConflict());

        send(get("/api/repairs/mine"), as(owner), "")
                .andExpect(jsonPath("$[0].staffNote").value("Washer replaced."));
    }

    @Test
    void thereIsALimitOnUnfinishedRequests() throws Exception {
        Long student = resident();
        int first = id(report(student, LEAK));
        for (int i = 0; i < 4; i++) {
            report(student, LEAK).andExpect(status().isCreated());
        }
        report(student, LEAK).andExpect(status().isConflict());

        send(post("/api/repairs/{id}/finish", first), admin(), "{}").andExpect(status().isOk());

        report(student, LEAK).andExpect(status().isCreated());
    }
}
