package io.github.mohsenbernaoui.residence;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import io.github.mohsenbernaoui.residence.auth.Account;
import io.github.mohsenbernaoui.residence.auth.AccountRepository;
import io.github.mohsenbernaoui.residence.auth.Role;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.oracle.OracleContainer;

/** The real application against a real Oracle database; only the token is stood in for. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTest {

    @ServiceConnection
    static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
            // Oracle opens its database on first start, which is slow on a busy machine.
            .withStartupTimeout(Duration.ofMinutes(5));

    static {
        ORACLE.start();
    }

    private static final AtomicInteger NEXT = new AtomicInteger();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected AccountRepository accounts;

    protected static String unique(String words) {
        return words + " " + NEXT.incrementAndGet();
    }

    protected Long student() {
        return accounts.save(new Account("s" + NEXT.incrementAndGet() + "@test.local", "x", "Test", "Student",
                Role.STUDENT)).getId();
    }

    protected static JwtRequestPostProcessor as(Long id) {
        return jwt().jwt(token -> token.subject(id.toString()).claim("role", "STUDENT"))
                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"));
    }

    protected static JwtRequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject("0").claim("role", "ADMIN"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, JwtRequestPostProcessor who, String json)
            throws Exception {
        return mvc.perform(request.with(who).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected long create(String url, String json) throws Exception {
        String body = send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url), admin(),
                json).andReturn().getResponse().getContentAsString();
        return body.startsWith("{") ? ((Number) com.jayway.jsonpath.JsonPath.read(body, "$.id")).longValue()
                : Long.parseLong(body);
    }

    /** A residence with one block of the given size, and the block's id. */
    protected long block(int residenceCapacity, int blockCapacity) throws Exception {
        long residence = create("/api/residences",
                "{\"name\":\"%s\",\"capacity\":%d}".formatted(unique("House"), residenceCapacity));
        return create("/api/residences/" + residence + "/blocks",
                "{\"name\":\"A\",\"capacity\":%d}".formatted(blockCapacity));
    }

    protected long room(long block, int number, String type) throws Exception {
        return create("/api/blocks/" + block + "/rooms",
                "{\"number\":%d,\"type\":\"%s\"}".formatted(number, type));
    }
}
