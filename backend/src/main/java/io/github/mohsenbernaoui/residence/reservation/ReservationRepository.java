package io.github.mohsenbernaoui.residence.reservation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Reservation> findAllByOrderByCreatedAtDesc();

    long countByRoomIdAndAcademicYearAndStatusIn(Long roomId, String year, Collection<ReservationStatus> statuses);

    boolean existsByStudentIdAndAcademicYearAndStatusIn(Long studentId, String year,
            Collection<ReservationStatus> statuses);

    record Taken(Long roomId, long beds) {
    }

    @Query("""
            select new io.github.mohsenbernaoui.residence.reservation.ReservationRepository$Taken(
                r.room.id, count(r))
            from Reservation r where r.academicYear = :year and r.status in :statuses group by r.room.id
            """)
    List<Taken> taken(String year, Collection<ReservationStatus> statuses);

    /** Beds in use this year, by room. */
    default Map<Long, Long> bedsTaken(String year) {
        return taken(year, ReservationStatus.ACTIVE).stream()
                .collect(Collectors.toMap(Taken::roomId, Taken::beds));
    }
}
