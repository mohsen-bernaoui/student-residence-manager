package io.github.mohsenbernaoui.residence.reservation;

import io.github.mohsenbernaoui.residence.auth.Account;
import io.github.mohsenbernaoui.residence.auth.AccountRepository;
import io.github.mohsenbernaoui.residence.config.Problem;
import io.github.mohsenbernaoui.residence.housing.Room;
import io.github.mohsenbernaoui.residence.housing.RoomRepository;
import java.time.Instant;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final AccountRepository accounts;
    private final RoomRepository rooms;

    ReservationService(ReservationRepository reservations, AccountRepository accounts, RoomRepository rooms) {
        this.reservations = reservations;
        this.accounts = accounts;
        this.rooms = rooms;
    }

    /**
     * One reservation per student per year, and never more than a room has beds. Both rows are locked
     * before counting, so requests that arrive together are judged one after the other.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReservationView reserve(Long studentId, Long roomId) {
        Account student = accounts.lockById(studentId).orElseThrow(() -> Problem.notFound("Account"));
        Room room = rooms.lockById(roomId).orElseThrow(() -> Problem.notFound("Room"));
        String year = AcademicYear.open();
        if (reservations.existsByStudentIdAndAcademicYearAndStatusIn(studentId, year, ReservationStatus.ACTIVE)) {
            throw Problem.conflict("You already have a reservation for " + year + ".");
        }
        if (reservations.countByRoomIdAndAcademicYearAndStatusIn(roomId, year, ReservationStatus.ACTIVE)
                >= room.getType().beds) {
            throw Problem.conflict("This room is full. Choose another one.");
        }
        return ReservationView.of(reservations.save(new Reservation(student, room, year, Instant.now())));
    }

    /** A student may only cancel their own; to them, another's does not exist. */
    @Transactional
    public ReservationView cancel(Long id, Long userId, boolean admin) {
        return change(id, found -> {
            if (!admin && !found.getStudent().getId().equals(userId)) {
                throw Problem.notFound("Reservation");
            }
            found.cancel();
        });
    }

    @Transactional
    public ReservationView decide(Long id, boolean accept) {
        return change(id, found -> {
            if (accept) {
                found.confirm();
            } else {
                found.reject();
            }
        });
    }

    private ReservationView change(Long id, Consumer<Reservation> action) {
        Reservation found = reservations.findById(id).orElseThrow(() -> Problem.notFound("Reservation"));
        action.accept(found);
        return ReservationView.of(found);
    }
}
