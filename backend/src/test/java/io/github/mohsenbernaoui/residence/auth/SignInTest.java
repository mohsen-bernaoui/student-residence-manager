package io.github.mohsenbernaoui.residence.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.mohsenbernaoui.residence.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class SignInTest extends ApiTest {

    @Autowired
    Captcha captcha;

    private String challenge() throws Exception {
        return JsonPath.read(mvc.perform(get("/api/auth/captcha")).andReturn().getResponse().getContentAsString(),
                "$.id");
    }

    private ResultActions register(String email, String id, String typed) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"long-enough-1","firstName":"Nour","lastName":"Jebali",
                 "captchaId":"%s","captcha":"%s","role":"ADMIN"}""".formatted(email, id, typed)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    @Test
    void signingUpNeedsThePictureSolvedAndAlwaysMakesAStudent() throws Exception {
        String id = challenge();
        register("nour@test.local", id, "wrong").andExpect(status().isBadRequest());
        // One try per picture, right or wrong.
        String again = challenge();
        String answer = captcha.peek(again);
        String body = register("Nour@Test.local", again, answer.toLowerCase())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andReturn().getResponse().getContentAsString();
        register("other@test.local", again, answer).andExpect(status().isBadRequest());

        String token = JsonPath.read(body, "$.token");
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.email").value("nour@test.local"));
        mvc.perform(get("/api/reservations").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void guessingAPasswordIsStopped() throws Exception {
        String id = challenge();
        register("guess@test.local", id, captcha.peek(id)).andExpect(status().isCreated());

        login("guess@test.local", "long-enough-1").andExpect(status().isOk());
        for (int i = 0; i < 5; i++) {
            login("guess@test.local", "nope").andExpect(status().isUnauthorized());
        }
        login("guess@test.local", "long-enough-1").andExpect(status().isTooManyRequests());
        login("unknown@test.local", "nope").andExpect(status().isUnauthorized());
    }
}
