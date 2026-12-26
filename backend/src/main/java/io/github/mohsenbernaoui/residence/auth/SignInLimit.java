package io.github.mohsenbernaoui.residence.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Stops password guessing: five wrong passwords for one address close it for a minute. */
@Component
class SignInLimit {

    private record Failures(int count, Instant since) {
    }

    private static final int ALLOWED = 5;
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    boolean blocked(String email) {
        Failures found = failures.get(email);
        return found != null && found.count() >= ALLOWED && recent(found);
    }

    void failed(String email) {
        if (failures.size() > 10_000) {
            failures.values().removeIf(old -> !recent(old));
        }
        failures.merge(email, new Failures(1, clock.instant()), (old, one) ->
                recent(old) ? new Failures(old.count() + 1, old.since()) : one);
    }

    void succeeded(String email) {
        failures.remove(email);
    }

    private boolean recent(Failures found) {
        return found.since().plus(WINDOW).isAfter(clock.instant());
    }
}
