package io.github.mohsenbernaoui.residence.housing;

import io.github.mohsenbernaoui.residence.config.Problem;
import io.github.mohsenbernaoui.residence.reservation.AcademicYear;
import io.github.mohsenbernaoui.residence.reservation.ReservationRepository;
import io.github.mohsenbernaoui.residence.reservation.ReservationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** The capacity rules: blocks fit in their residence, beds fit in their block, people fit in their room. */
@Service
public class HousingService {

    private final UniversityRepository universities;
    private final ResidenceRepository residences;
    private final BlockRepository blocks;
    private final RoomRepository rooms;
    private final ReservationRepository reservations;

    HousingService(UniversityRepository universities, ResidenceRepository residences, BlockRepository blocks,
            RoomRepository rooms, ReservationRepository reservations) {
        this.universities = universities;
        this.residences = residences;
        this.blocks = blocks;
        this.rooms = rooms;
        this.reservations = reservations;
    }

    @Transactional(readOnly = true)
    public List<Views.ResidenceSummary> list() {
        Map<Long, Long> taken = reservations.bedsTaken(AcademicYear.open());
        return residences.findAllByOrderByName().stream()
                .map(residence -> summary(residence, rooms.findByBlockResidenceIdOrderByNumber(residence.getId()),
                        taken))
                .toList();
    }

    @Transactional(readOnly = true)
    public Views.ResidenceDetail detail(Long id) {
        Residence residence = residences.findById(id).orElseThrow(() -> Problem.notFound("Residence"));
        String year = AcademicYear.open();
        Map<Long, Long> taken = reservations.bedsTaken(year);
        List<Room> all = rooms.findByBlockResidenceIdOrderByNumber(id);
        List<Views.BlockView> views = blocks.findByResidenceIdOrderByName(id).stream()
                .map(block -> {
                    List<Room> inside = all.stream().filter(room -> room.getBlock().getId().equals(block.getId()))
                            .toList();
                    return new Views.BlockView(block.getId(), block.getName(), block.getCapacity(), beds(inside),
                            inside.stream().map(room -> new Views.RoomView(room.getId(), room.getNumber(),
                                    room.getType(), room.getType().beds, free(room, taken))).toList());
                })
                .toList();
        return new Views.ResidenceDetail(summary(residence, all, taken), year, views);
    }

    public Residence addResidence(String name, int capacity, Long universityId) {
        return residences.save(new Residence(name, capacity, university(universityId)));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void changeResidence(Long id, String name, int capacity, Long universityId) {
        Residence residence = residences.lockById(id).orElseThrow(() -> Problem.notFound("Residence"));
        int used = blocks.findByResidenceIdOrderByName(id).stream().mapToInt(Block::getCapacity).sum();
        if (capacity < used) {
            throw Problem.conflict("Its blocks already add up to " + used + " beds.");
        }
        residence.change(name, capacity, university(universityId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long addBlock(Long residenceId, String name, int capacity) {
        Residence residence = residences.lockById(residenceId).orElseThrow(() -> Problem.notFound("Residence"));
        fitInResidence(residence, null, capacity);
        return blocks.save(new Block(residence, name, capacity)).getId();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void changeBlock(Long id, String name, int capacity) {
        Long residenceId = blocks.findById(id).orElseThrow(() -> Problem.notFound("Block")).getResidence().getId();
        Residence residence = residences.lockById(residenceId).orElseThrow(() -> Problem.notFound("Residence"));
        Block block = blocks.lockById(id).orElseThrow(() -> Problem.notFound("Block"));
        int used = beds(rooms.findByBlockId(id));
        if (capacity < used) {
            throw Problem.conflict("Its rooms already have " + used + " beds.");
        }
        fitInResidence(residence, block, capacity);
        block.change(name, capacity);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long addRoom(Long blockId, int number, RoomType type) {
        Block block = blocks.lockById(blockId).orElseThrow(() -> Problem.notFound("Block"));
        fitInBlock(block, null, type);
        return rooms.save(new Room(block, number, type, LocalDate.now())).getId();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void changeRoom(Long id, int number, RoomType type) {
        Long blockId = rooms.findById(id).orElseThrow(() -> Problem.notFound("Room")).getBlock().getId();
        Block block = blocks.lockById(blockId).orElseThrow(() -> Problem.notFound("Block"));
        Room room = rooms.lockById(id).orElseThrow(() -> Problem.notFound("Room"));
        long people = activeIn(id);
        if (type.beds < people) {
            throw Problem.conflict(people + " students already hold a bed in this room.");
        }
        fitInBlock(block, room, type);
        room.change(number, type);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeRoom(Long id) {
        Room room = rooms.lockById(id).orElseThrow(() -> Problem.notFound("Room"));
        if (activeIn(id) > 0) {
            throw Problem.conflict("This room has reservations. Cancel or reject them first.");
        }
        rooms.delete(room);
    }

    @Transactional(readOnly = true)
    public List<Views.CleaningTask> dueForCleaning() {
        LocalDate due = LocalDate.now().minusDays(Room.CLEAN_EVERY_DAYS);
        return rooms.findByLastCleanedOnLessThanEqualOrderByLastCleanedOnAsc(due).stream()
                .map(room -> new Views.CleaningTask(room.getId(), room.getNumber(), room.getBlock().getName(),
                        room.getBlock().getResidence().getName(), room.getLastCleanedOn(), room.cleaningDueOn()))
                .toList();
    }

    @Transactional
    public void markCleaned(Long roomId) {
        rooms.findById(roomId).orElseThrow(() -> Problem.notFound("Room")).cleaned(LocalDate.now());
    }

    private University university(Long id) {
        return id == null ? null : universities.findById(id)
                .orElseThrow(() -> Problem.badRequest("That university does not exist."));
    }

    private long activeIn(Long roomId) {
        return reservations.countByRoomIdAndAcademicYearAndStatusIn(roomId, AcademicYear.open(),
                ReservationStatus.ACTIVE);
    }

    private void fitInResidence(Residence residence, Block changed, int capacity) {
        int others = blocks.findByResidenceIdOrderByName(residence.getId()).stream()
                .filter(block -> changed == null || !block.getId().equals(changed.getId()))
                .mapToInt(Block::getCapacity).sum();
        if (others + capacity > residence.getCapacity()) {
            throw Problem.conflict("Only " + (residence.getCapacity() - others) + " beds are left in "
                    + residence.getName() + ".");
        }
    }

    private void fitInBlock(Block block, Room changed, RoomType type) {
        int others = beds(rooms.findByBlockId(block.getId()).stream()
                .filter(room -> changed == null || !room.getId().equals(changed.getId()))
                .toList());
        if (others + type.beds > block.getCapacity()) {
            throw Problem.conflict("Only " + (block.getCapacity() - others) + " beds are left in "
                    + block.getName() + ".");
        }
    }

    private static int beds(List<Room> rooms) {
        return rooms.stream().mapToInt(room -> room.getType().beds).sum();
    }

    private static int free(Room room, Map<Long, Long> taken) {
        return (int) Math.max(0, room.getType().beds - taken.getOrDefault(room.getId(), 0L));
    }

    private static Views.ResidenceSummary summary(Residence residence, List<Room> rooms, Map<Long, Long> taken) {
        University university = residence.getUniversity();
        return new Views.ResidenceSummary(residence.getId(), residence.getName(), residence.getCapacity(),
                university == null ? null : university.getId(),
                university == null ? null : university.getName(),
                university == null ? null : university.getCity(),
                beds(rooms), rooms.stream().mapToInt(room -> free(room, taken)).sum());
    }
}
