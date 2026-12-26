package io.github.mohsenbernaoui.residence.housing;

import io.github.mohsenbernaoui.residence.config.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reading residences is public. Everything else here is for admins (see {@code SecurityConfig}). */
@RestController
@RequestMapping("/api")
class HousingController {

    record UniversityEdit(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 60) String city) {
    }

    record ResidenceEdit(@NotBlank @Size(max = 100) String name, @Min(1) @Max(10_000) int capacity,
            Long universityId) {
    }

    record BlockEdit(@NotBlank @Size(max = 60) String name, @Min(1) @Max(2_000) int capacity) {
    }

    record RoomEdit(@Min(1) @Max(9_999) int number, @NotNull RoomType type) {
    }

    private final HousingService service;
    private final UniversityRepository universities;
    private final ResidenceRepository residences;
    private final BlockRepository blocks;

    HousingController(HousingService service, UniversityRepository universities, ResidenceRepository residences,
            BlockRepository blocks) {
        this.service = service;
        this.universities = universities;
        this.residences = residences;
        this.blocks = blocks;
    }

    @GetMapping("/universities")
    List<University> universities() {
        return universities.findAllByOrderByName();
    }

    @PostMapping("/universities")
    @ResponseStatus(HttpStatus.CREATED)
    University addUniversity(@Valid @RequestBody UniversityEdit edit) {
        return universities.save(new University(edit.name(), edit.city()));
    }

    @PutMapping("/universities/{id}")
    @Transactional
    public University changeUniversity(@PathVariable Long id, @Valid @RequestBody UniversityEdit edit) {
        University university = universities.findById(id).orElseThrow(() -> Problem.notFound("University"));
        university.rename(edit.name(), edit.city());
        return university;
    }

    @DeleteMapping("/universities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeUniversity(@PathVariable Long id) {
        universities.deleteById(id);
    }

    @GetMapping("/residences")
    List<Views.ResidenceSummary> residences() {
        return service.list();
    }

    @GetMapping("/residences/{id}")
    Views.ResidenceDetail residence(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/residences")
    @ResponseStatus(HttpStatus.CREATED)
    Long addResidence(@Valid @RequestBody ResidenceEdit edit) {
        return service.addResidence(edit.name(), edit.capacity(), edit.universityId()).getId();
    }

    @PutMapping("/residences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeResidence(@PathVariable Long id, @Valid @RequestBody ResidenceEdit edit) {
        service.changeResidence(id, edit.name(), edit.capacity(), edit.universityId());
    }

    @DeleteMapping("/residences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeResidence(@PathVariable Long id) {
        residences.deleteById(id);
    }

    @PostMapping("/residences/{id}/blocks")
    @ResponseStatus(HttpStatus.CREATED)
    Long addBlock(@PathVariable Long id, @Valid @RequestBody BlockEdit edit) {
        return service.addBlock(id, edit.name(), edit.capacity());
    }

    @PutMapping("/blocks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeBlock(@PathVariable Long id, @Valid @RequestBody BlockEdit edit) {
        service.changeBlock(id, edit.name(), edit.capacity());
    }

    @DeleteMapping("/blocks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeBlock(@PathVariable Long id) {
        blocks.deleteById(id);
    }

    @PostMapping("/blocks/{id}/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    Long addRoom(@PathVariable Long id, @Valid @RequestBody RoomEdit edit) {
        return service.addRoom(id, edit.number(), edit.type());
    }

    @PutMapping("/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeRoom(@PathVariable Long id, @Valid @RequestBody RoomEdit edit) {
        service.changeRoom(id, edit.number(), edit.type());
    }

    @DeleteMapping("/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeRoom(@PathVariable Long id) {
        service.removeRoom(id);
    }

    @GetMapping("/cleaning")
    List<Views.CleaningTask> cleaning() {
        return service.dueForCleaning();
    }

    @PostMapping("/rooms/{id}/cleaned")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cleaned(@PathVariable Long id) {
        service.markCleaned(id);
    }
}
