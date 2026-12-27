package io.github.mohsenbernaoui.residence.repair;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepairRepository extends JpaRepository<RepairRequest, Long> {

    List<RepairRequest> findAllByOrderByCreatedAtDesc();

    List<RepairRequest> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    long countByStudentIdAndStatusNot(Long studentId, RepairStatus status);
}
