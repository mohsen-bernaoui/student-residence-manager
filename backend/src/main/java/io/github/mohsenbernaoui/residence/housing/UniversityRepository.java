package io.github.mohsenbernaoui.residence.housing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UniversityRepository extends JpaRepository<University, Long> {

    List<University> findAllByOrderByName();
}
