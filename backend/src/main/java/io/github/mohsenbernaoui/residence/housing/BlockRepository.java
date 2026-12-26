package io.github.mohsenbernaoui.residence.housing;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BlockRepository extends JpaRepository<Block, Long> {

    List<Block> findByResidenceIdOrderByName(Long residenceId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Block b where b.id = :id")
    Optional<Block> lockById(Long id);
}
