package io.github.mohsenbernaoui.residence.repair;

import io.github.mohsenbernaoui.residence.auth.Account;
import io.github.mohsenbernaoui.residence.auth.AccountRepository;
import io.github.mohsenbernaoui.residence.config.Problem;
import io.github.mohsenbernaoui.residence.reservation.ReservationRepository;
import io.github.mohsenbernaoui.residence.reservation.ReservationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Residents report and follow problems; staff work through them. */
@RestController
@RequestMapping("/api/repairs")
class RepairController {

    static final int MOST_UNFINISHED = 5;

    record NewRepair(@NotNull RepairCategory category, @NotBlank @Size(max = 500) String description) {
    }

    record Finish(@Size(max = 300) String note) {
    }

    record View(Long id, String student, String residence, String block, int room, RepairCategory category,
            String description, RepairStatus status, String staffNote, Instant createdAt) {

        static View of(RepairRequest repair) {
            var room = repair.getRoom();
            return new View(repair.getId(), repair.getStudent().getName(), room.getBlock().getResidence().getName(),
                    room.getBlock().getName(), room.getNumber(), repair.getCategory(), repair.getDescription(),
                    repair.getStatus(), repair.getStaffNote(), repair.getCreatedAt());
        }
    }

    private final RepairRepository repairs;
    private final ReservationRepository reservations;
    private final AccountRepository accounts;

    RepairController(RepairRepository repairs, ReservationRepository reservations, AccountRepository accounts) {
        this.repairs = repairs;
        this.reservations = reservations;
        this.accounts = accounts;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<View> all() {
        return repairs.findAllByOrderByCreatedAtDesc().stream().map(View::of).toList();
    }

    @GetMapping("/mine")
    @Transactional(readOnly = true)
    public List<View> mine(@AuthenticationPrincipal Jwt jwt) {
        return repairs.findByStudentIdOrderByCreatedAtDesc(userId(jwt)).stream().map(View::of).toList();
    }

    /** The room comes from the resident's own confirmed reservation, never from the request. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public View report(@Valid @RequestBody NewRepair body, @AuthenticationPrincipal Jwt jwt) {
        Account student = accounts.lockById(userId(jwt)).orElseThrow(() -> Problem.notFound("Account"));
        var room = reservations.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .filter(reservation -> reservation.getStatus() == ReservationStatus.CONFIRMED)
                .findFirst()
                .orElseThrow(() -> Problem.conflict("You can report a problem once your room is confirmed."))
                .getRoom();
        if (repairs.countByStudentIdAndStatusNot(student.getId(), RepairStatus.DONE) >= MOST_UNFINISHED) {
            throw Problem.conflict("You have " + MOST_UNFINISHED + " unfinished requests. Staff will get to them.");
        }
        return View.of(repairs.save(
                new RepairRequest(room, student, body.category(), body.description(), Instant.now())));
    }

    @PostMapping("/{id}/start")
    @Transactional
    public View start(@PathVariable Long id) {
        RepairRequest repair = find(id);
        repair.start(Instant.now());
        return View.of(repair);
    }

    @PostMapping("/{id}/finish")
    @Transactional
    public View finish(@PathVariable Long id, @Valid @RequestBody Finish body) {
        RepairRequest repair = find(id);
        repair.finish(body.note(), Instant.now());
        return View.of(repair);
    }

    private RepairRequest find(Long id) {
        return repairs.findById(id).orElseThrow(() -> Problem.notFound("Repair request"));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
