package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByBlockResidenceIdOrderByNumber(Long residenceId);

    List<Room> findByBlockId(Long blockId);

    List<Room> findByLastCleanedOnLessThanEqualOrderByLastCleanedOnAsc(LocalDate day);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> lockById(Long id);
}
