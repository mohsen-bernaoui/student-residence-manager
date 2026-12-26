package io.github.mohsenbernaoui.residence.reservation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Who may call what is decided in {@code SecurityConfig}: anything not opened there is for admins. */
@RestController
@RequestMapping("/api/reservations")
class ReservationController {

    record Request(@NotNull Long roomId) {
    }

    private final ReservationService service;
    private final ReservationRepository reservations;

    ReservationController(ReservationService service, ReservationRepository reservations) {
        this.service = service;
        this.reservations = reservations;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ReservationView> all() {
        return reservations.findAllByOrderByCreatedAtDesc().stream().map(ReservationView::of).toList();
    }

    @GetMapping("/mine")
    @Transactional(readOnly = true)
    public List<ReservationView> mine(@AuthenticationPrincipal Jwt jwt) {
        return reservations.findByStudentIdOrderByCreatedAtDesc(userId(jwt)).stream()
                .map(ReservationView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ReservationView reserve(@Valid @RequestBody Request request, @AuthenticationPrincipal Jwt jwt) {
        return service.reserve(userId(jwt), request.roomId());
    }

    @PostMapping("/{id}/cancel")
    ReservationView cancel(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.cancel(id, userId(jwt), "ADMIN".equals(jwt.getClaimAsString("role")));
    }

    @PostMapping("/{id}/confirm")
    ReservationView confirm(@PathVariable Long id) {
        return service.decide(id, true);
    }

    @PostMapping("/{id}/reject")
    ReservationView reject(@PathVariable Long id) {
        return service.decide(id, false);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
