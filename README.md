# Dorma: student residence reservations

[![CI](https://github.com/mohsen-bernaoui/student-residence-manager/actions/workflows/ci.yml/badge.svg)](https://github.com/mohsen-bernaoui/student-residence-manager/actions/workflows/ci.yml)

Students see which beds are free, reserve one and follow the approval. Residence staff manage
universities, residences, blocks, rooms, requests and cleaning. Spring Boot API, Angular front end,
Oracle Database.

![The residences and their free beds](docs/screenshots/home.png)

| | |
| --- | --- |
| ![Rooms with their free beds](docs/screenshots/residence.png) | ![Reserving a room](docs/screenshots/reserve.png) |
| ![Requests waiting for staff](docs/screenshots/approvals.png) | ![Rooms due for cleaning](docs/screenshots/cleaning.png) |

## Run it

```bash
docker compose up --build --wait
```

Open <http://localhost:4500>. The first build takes a few minutes.

| Sign in as | Password |
| --- | --- |
| `student@residence.local` | `Demo-pass-2026` |
| `admin@residence.local` | `Demo-pass-2026` |

These accounts and the made-up residences exist only while the `demo` profile is on, which is the
default in `docker-compose.yml` for trying it out. To start empty, set `SPRING_PROFILES_ACTIVE=` and
give `ADMIN_EMAIL` and `ADMIN_PASSWORD` for your first administrator. Set `JWT_SECRET` (32 characters
or more) to keep people signed in across restarts. `docker compose down -v` removes everything.

## The rules it enforces

- A university has at most one residence.
- Block capacities never add up to more than the residence holds, and room beds never exceed the
  block.
- A room never takes more students than it has beds, and a student holds one bed per academic year.
  Both hold when requests arrive at the same moment, because the rows are locked before counting.
- A room cannot be shrunk or deleted under students who hold a bed in it.
- A request starts as pending; staff confirm or reject it; the student may cancel.
- Rooms are due for cleaning three days after the last one.

## Security

- The API is closed by default: only browsing residences and signing in are public, a short list is
  open to signed-in students, and everything else needs an administrator.
- Passwords are stored with BCrypt. Sign-in returns a signed token that expires after four hours.
  The role in it is set by the server; sign-up always creates a student.
- Five wrong passwords close an address for a minute.
- Sign-up asks you to copy characters from a picture that the server draws. No third-party service
  sees visitors.

## Oracle notes

- The demo runs [Oracle Database Free](https://www.oracle.com/database/free/) from the `gvenzl/oracle-free`
  image. The first start takes a minute or two while the database opens.
- A reservation locks the student and the room with `SELECT ... FOR UPDATE` before counting beds, under
  read-committed isolation. The concurrency tests run against the same engine.
- `NUMBER` is a reserved word, so a room's number is stored in `room_number`.

## Built with

Java 17, Spring Boot 4.2 (Web MVC, Security, Data JPA, Validation), Flyway, Oracle Database 23ai Free, Angular 22 with
Angular Material, Docker Compose, GitHub Actions.

## Tests

| What | Command |
| --- | --- |
| API against a real Oracle database, including concurrent reservations (needs Docker) | `cd backend && ./mvnw verify` |
| Angular | `cd frontend && npm ci && npx ng test --watch=false` |
| Browser tests on the running stack, with accessibility scans | `cd e2e && npm ci && npx playwright install chromium && npx playwright test` |

## Background

This started in late 2023 as a team study project at Esprit: a Spring Boot API with an Angular front
end. The history of the original API is kept here. The team: Mohsen Bernaoui, Baha Eddine Dridi,
Sarra Touhami, Farah Zekri, Oumaima Fersi and [BAferiel](https://github.com/BAferiel).

The current code is my 2026 rewrite: a new data model with migrations, server-side authorization,
the capacity rules above, a new front end and tests.

## Known limits

- The picture check has no audio alternative, so someone who cannot see it needs staff to create the
  account. It slows casual scripts and would not stop a determined one.
- The picture answers and the sign-in counter live in memory, so they assume one API instance.
- No email notifications, password reset or payments.
- A browser scan found no WCAG A or AA violations on the tested pages. It has not been checked with a
  screen reader.
