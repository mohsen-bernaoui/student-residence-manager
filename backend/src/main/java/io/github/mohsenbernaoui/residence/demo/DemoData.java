package io.github.mohsenbernaoui.residence.demo;

import io.github.mohsenbernaoui.residence.auth.Account;
import io.github.mohsenbernaoui.residence.auth.AccountRepository;
import io.github.mohsenbernaoui.residence.auth.Role;
import io.github.mohsenbernaoui.residence.housing.Block;
import io.github.mohsenbernaoui.residence.housing.BlockRepository;
import io.github.mohsenbernaoui.residence.housing.Residence;
import io.github.mohsenbernaoui.residence.housing.ResidenceRepository;
import io.github.mohsenbernaoui.residence.housing.Room;
import io.github.mohsenbernaoui.residence.housing.RoomRepository;
import io.github.mohsenbernaoui.residence.housing.RoomType;
import io.github.mohsenbernaoui.residence.housing.University;
import io.github.mohsenbernaoui.residence.housing.UniversityRepository;
import io.github.mohsenbernaoui.residence.repair.RepairCategory;
import io.github.mohsenbernaoui.residence.repair.RepairRepository;
import io.github.mohsenbernaoui.residence.repair.RepairRequest;
import io.github.mohsenbernaoui.residence.reservation.AcademicYear;
import io.github.mohsenbernaoui.residence.reservation.Reservation;
import io.github.mohsenbernaoui.residence.reservation.ReservationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Made-up universities, rooms and students, for the {@code demo} profile only. */
@Component
@Profile("demo")
class DemoData implements ApplicationRunner {

    private static final String PASSWORD = "Demo-pass-2026";

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final UniversityRepository universities;
    private final ResidenceRepository residences;
    private final BlockRepository blocks;
    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final RepairRepository repairs;

    DemoData(AccountRepository accounts, PasswordEncoder passwords, UniversityRepository universities,
            ResidenceRepository residences, BlockRepository blocks, RoomRepository rooms,
            ReservationRepository reservations, RepairRepository repairs) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.universities = universities;
        this.residences = residences;
        this.blocks = blocks;
        this.rooms = rooms;
        this.reservations = reservations;
        this.repairs = repairs;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (universities.count() > 0) {
            return;
        }
        account("admin@residence.local", "Amal", "Gharbi", Role.ADMIN);
        List<Account> students = new ArrayList<>();
        students.add(account("student@residence.local", "Sami", "Trabelsi", Role.STUDENT));
        for (String[] name : new String[][] {{"Lina", "Moreau"}, {"Youssef", "Ayari"}, {"Nour", "Jebali"},
                {"Omar", "Sassi"}, {"Mariem", "Khelifi"}}) {
            students.add(account(name[0].toLowerCase() + "@residence.local", name[0], name[1], Role.STUDENT));
        }

        List<Room> made = new ArrayList<>();
        made.addAll(residence("Les Oliviers", 120, "North Engineering School", "Tunis", "A", "B"));
        made.addAll(residence("Jasmine House", 80, "Coastal University", "Sousse", "East", "West"));
        made.addAll(residence("Cedar Court", 60, "Southern Institute of Technology", "Sfax", "Main"));
        universities.save(new University("Hill Country Business School", "Bizerte"));

        String year = AcademicYear.open();
        // The first student is left without a reservation, so signing in shows how to make one.
        int[] roomOf = {0, 1, 1, 2, 6};
        for (int i = 0; i < roomOf.length; i++) {
            Reservation reservation = new Reservation(students.get(i + 1), made.get(roomOf[i]), year, Instant.now());
            if (i < 3) {
                reservation.confirm();
            }
            reservations.save(reservation);
        }

        // One request in each state, from the three residents with a confirmed room.
        RepairRequest heating = repair(students.get(1), made.get(roomOf[0]), RepairCategory.HEATING,
                "The radiator stays cold, even turned all the way up.");
        heating.start(Instant.now());
        RepairRequest sink = repair(students.get(2), made.get(roomOf[1]), RepairCategory.PLUMBING,
                "The sink drains very slowly.");
        RepairRequest socket = repair(students.get(3), made.get(roomOf[2]), RepairCategory.ELECTRICITY,
                "The socket by the desk is loose.");
        socket.finish("Socket replaced on Tuesday.", Instant.now());
        repairs.saveAll(List.of(heating, sink, socket));
    }

    private static RepairRequest repair(Account student, Room room, RepairCategory category, String description) {
        return new RepairRequest(room, student, category, description, Instant.now());
    }

    private Account account(String email, String first, String last, Role role) {
        return accounts.save(new Account(email, passwords.encode(PASSWORD), first, last, role));
    }

    private List<Room> residence(String name, int capacity, String university, String city, String... blockNames) {
        Residence residence = residences.save(
                new Residence(name, capacity, universities.save(new University(university, city))));
        List<Room> made = new ArrayList<>();
        RoomType[] types = {RoomType.SINGLE, RoomType.DOUBLE, RoomType.DOUBLE, RoomType.TRIPLE, RoomType.SINGLE,
            RoomType.DOUBLE};
        for (int b = 0; b < blockNames.length; b++) {
            Block block = blocks.save(new Block(residence, "Block " + blockNames[b], 20));
            for (int i = 0; i < types.length; i++) {
                // Every third room is due for cleaning, so the cleaning list has something in it.
                LocalDate cleaned = LocalDate.now().minusDays(i % 3 == 0 ? 4 : 1);
                made.add(rooms.save(new Room(block, (b + 1) * 100 + i + 1, types[i], cleaned)));
            }
        }
        return made;
    }
}
