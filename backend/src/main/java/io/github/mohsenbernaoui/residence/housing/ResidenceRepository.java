package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ResidenceRepository extends JpaRepository<Residence, Long> {

    List<Residence> findAllByOrderByName();

    /** Held while capacities are added up, so two changes cannot both fit into the same space. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Residence r where r.id = :id")
    Optional<Residence> lockById(Long id);
}
