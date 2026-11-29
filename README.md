# Branch Appointment Booking

A full-stack application for customers to book an appointment at a bank branch.

- Customers choose a **branch**, a **date** and a free **time slot**, then enter their details.
- When the booking succeeds, the customer gets a **confirmation email**. The email is simulated: it lands in a local fake inbox.
- A slot **can never be double-booked**. The database enforces this, so it holds even when many requests arrive at the same moment.
- Customers can **look up and cancel** a booking with their reference number and email address. A cancelled slot becomes free again.
- **Staff** sign in at `/admin` to add and edit branches and their opening hours, and to see who is booked at a branch on a day.

| Booking form | Confirmation | Manage booking |
|---|---|---|
| ![Booking form](docs/screenshots/1-booking-form.png) | ![Confirmation](docs/screenshots/2-confirmation.png) | ![Cancelled](docs/screenshots/3-manage-cancelled.png) |

| Staff: branches | Staff: edit opening hours | Staff: a day's bookings |
|---|---|---|
| ![Branch list](docs/screenshots/4-admin-branches.png) | ![Edit hours](docs/screenshots/5-admin-edit-hours.png) | ![Bookings](docs/screenshots/6-admin-bookings.png) |

**Tech stack:** Java 21, Spring Boot 4, Spring Security, Spring Data JPA (Hibernate), PostgreSQL 16, Flyway, React 19, TypeScript, Vite, JUnit 5, Testcontainers, Vitest, React Testing Library, Docker.

---

## 1. Quick start (Docker)

Requirements: Docker with Docker Compose.

```bash
docker compose up --build
```

| What | URL |
|---|---|
| Web app | http://localhost:8080 |
| Staff admin (user `admin`, password `admin`) | http://localhost:8080/admin |
| API docs (Swagger UI) | http://localhost:8080/swagger-ui.html |
| Fake email inbox (Mailpit) | http://localhost:8025 |
| Health check | http://localhost:8080/actuator/health |

Compose starts three containers:

- `db` runs PostgreSQL.
- `mailpit` is a fake SMTP server with a web inbox.
- `app` is this application.

On first start, Flyway creates the tables and loads 5 sample branches. To stop and delete the data, run `docker compose down -v`.

### Using only the Dockerfile

The root `Dockerfile` builds the whole project into one image: the React app is bundled inside the Spring Boot jar. The container needs a PostgreSQL database:

```bash
docker build -t appointment-booking .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/booking \
  -e DB_USERNAME=booking -e DB_PASSWORD=booking \
  appointment-booking
```

### Hosting a live demo (Render + Neon, free tiers)

The same `Dockerfile` runs on [Render](https://render.com). `render.yaml` describes the service, and the database is a free [Neon](https://neon.tech) PostgreSQL instance.

1. In Neon, create a project and copy its connection details.
2. In Render, choose **New > Blueprint**, select this repository, and fill in the secrets:
   - `DB_URL`: `jdbc:postgresql://<neon-host>/<database>?sslmode=require`
   - `DB_USERNAME` and `DB_PASSWORD`: the Neon user and password.
   - `ADMIN_PASSWORD`: a strong password of your choice for the admin pages, so the public demo never uses the default.
3. Render builds the image and starts the app. Flyway creates the tables on first start.

In the demo, confirmation emails are written to the Render logs (`EMAIL_MODE=LOG`). A free Render service sleeps after 15 minutes without traffic, so the first request after a pause takes about a minute.

## 2. Running the tests

| Part | Command | What it needs |
|---|---|---|
| Backend | `cd backend && ./mvnw verify` | Java 21 and a running Docker (Testcontainers starts a real PostgreSQL) |
| Frontend | `cd frontend && npm ci && npm test` | Node 22 |

What is tested:

- **`BookingRulesTest`** (unit test, no Spring) covers the date and time rules: building the slot grid, closed days, the booking window, times off the grid, and slots that have already passed.
- **`BookingApiIntegrationTest`** calls the REST API against a real PostgreSQL. It checks status codes and JSON, validation errors, 409 on a taken slot, lookup and cancel, re-booking a cancelled slot, and that an email goes out only for successful bookings.
- **`AdminBranchApiIntegrationTest`** covers the staff API: admin URLs need the login (401 without it, and no browser pop-up), creating a branch that customers can book at straight away, 409 on a duplicate code, 400 with field errors (including closing before opening and a day listed twice), new hours changing the slots, refusing hours that would strand an upcoming booking, and listing a day's bookings.
- **`DoubleBookingConcurrencyTest`** has 20 threads book the same slot at the same instant. It asserts that **exactly one** succeeds and the database holds one row.
- **Frontend tests** cover the booking flow, refreshing the slots after a 409, live field validation (an error appears on blur, clears on the keystroke that fixes it and comes back if the value breaks again), server field errors, look up and cancel, the Capitec header, the slot picker states, and the staff page (wrong password, editing opening hours, checking a new branch before sending it, a day's bookings).

The GitHub Actions workflow in `.github/workflows/ci.yml` runs all of these on every push.

## 3. Running locally without Docker (for development)

```bash
# 1. A database (any PostgreSQL 16 works; this one-liner uses Docker)
docker run -d --name booking-db -p 5432:5432 \
  -e POSTGRES_DB=booking -e POSTGRES_USER=booking -e POSTGRES_PASSWORD=booking postgres:16-alpine

# 2. Backend on :8080 (emails are printed to the log by default)
cd backend && ./mvnw spring-boot:run

# 3. Frontend on :5173 with hot reload (calls to /api are proxied to :8080)
cd frontend && npm install && npm run dev
```

### Configuration (environment variables)

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/booking`, `booking`, `booking` | Database connection |
| `EMAIL_MODE` | `LOG` | `LOG` prints emails to the log. `SMTP` sends them through `MAIL_HOST:MAIL_PORT`. |
| `MAIL_HOST` / `MAIL_PORT` / `MAIL_FROM` | `localhost`, `1025`, `appointments@example.co.za` | SMTP settings |
| `APP_TIME_ZONE` | `Africa/Johannesburg` | Time zone that decides what "today" and "now" are |
| `BOOKING_MAX_DAYS_AHEAD` | `30` | How far ahead customers may book |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin`, `admin` | The staff login for `/admin` and `/api/admin/**`. **Set your own on any shared or public deployment.** |

---

## 4. API

All errors use one JSON format ([RFC 9457 problem details](https://www.rfc-editor.org/rfc/rfc9457)):
`{"status": 409, "title": "Slot unavailable", "detail": "This time slot has just been booked..."}`.
Validation errors add an `errors` object (`{"customerEmail": "Please enter a valid email address."}`).

| Method & path | Purpose | Success | Errors |
|---|---|---|---|
| `GET /api/branches` | List branches with opening hours | 200 | |
| `GET /api/branches/{id}` | One branch | 200 | 404 |
| `GET /api/branches/{id}/slots?date=2026-12-08` | Slots for a day, each with `available: true/false` | 200 | 404, 422 (date outside booking window) |
| `POST /api/bookings` | Create a booking | 201 | 400 (validation), 404 (branch), **409 (slot taken)**, 422 (closed / past / not a valid time) |
| `POST /api/bookings/lookup` | Find a booking by `reference` + `email` | 200 | 404 |
| `POST /api/bookings/{reference}/cancel` | Cancel (body: `email`) | 200 | 404, 422 (already cancelled / in the past) |

**Staff endpoints** need the staff login with HTTP Basic (`curl -u admin:admin ...`). Without it they return 401.

| Method & path | Purpose | Success | Errors |
|---|---|---|---|
| `GET /api/admin/branches` | List branches (the admin page also uses it to check the login) | 200 | 401 |
| `POST /api/admin/branches` | Create a branch with its opening hours | 201 | 400, 401, 409 (code taken) |
| `PUT /api/admin/branches/{id}` | Replace a branch's details and opening hours | 200 | 400, 401, 404, 409, 422 (would strand an upcoming booking) |
| `GET /api/admin/branches/{id}/bookings?date=2026-12-08` | All bookings at the branch that day, with customer details | 200 | 401, 404 |

A branch body looks like this. A day that is not listed is closed:

```json
{"code": "CPT-CBD", "name": "Cape Town CBD", "address": "10 Adderley Street", "city": "Cape Town",
 "slotDurationMinutes": 30,
 "openingHours": [{"dayOfWeek": "MONDAY", "openTime": "08:00", "closeTime": "17:00"},
                  {"dayOfWeek": "SATURDAY", "openTime": "08:00", "closeTime": "13:00"}]}
```

Example:

```bash
curl -X POST http://localhost:8080/api/bookings -H 'Content-Type: application/json' -d '{
  "branchId": 1, "date": "2026-12-08", "startTime": "09:30",
  "customerName": "Thandi Mokoena", "customerEmail": "thandi@example.com",
  "customerPhone": "0821234567", "reason": "Open a savings account"
}'
```

---

## 5. Architecture

```
 Browser (React SPA)
      │  JSON over HTTP  (/api/...)
      ▼
┌──────────────────────── Spring Boot application ────────────────────────┐
│  Security         /api/admin/** needs the staff login (HTTP Basic)      │
│  Controllers      BranchController, SlotController, BookingController,  │  HTTP + validation only
│                   AdminBranchController                                 │
│        │                                                                │
│  Services         BranchService, SlotService, BookingService,           │  use cases, transactions
│                   AdminBranchService                                    │
│        │          BookingRules (date/time rules, pure Java)             │
│        │                                                                │
│  Repositories     BranchRepository, BookingRepository (Spring Data JPA) │  database access
│        │                                                                │
│  Events ──after commit──▶ BookingEmailListener ──@Async──▶ EmailService │  confirmation email
└────────┼────────────────────────────────────────────────────────┼───────┘
         ▼                                                        ▼
   PostgreSQL (schema by Flyway)                         SMTP → Mailpit (fake inbox)
```

The code is organised **by feature**, and each package has its own layers:

```
backend/src/main/java/za/co/capitec/booking/
├── branch/         Branch + OpeningHours entities, repository, service, controller
├── booking/        Booking entity, BookingRules, SlotService, BookingService, controllers, DTOs, events
├── admin/          Staff use cases: AdminBranchController, AdminBranchService, BranchRequest
├── notification/   BookingEmailListener (reacts to events), EmailService (builds/sends email)
├── common/         Exceptions + ApiExceptionHandler (exceptions → HTTP status + JSON)
└── config/         Typed settings (AppProperties), SecurityConfig, Clock, @Async, SPA route forwarding
backend/src/main/resources/db/migration/   V1 schema, V2 sample branches
frontend/src/
├── api/            client.ts (fetch wrapper, ApiError) and types.ts (mirror of the Java DTOs)
├── pages/          BookingPage, ManageBookingPage, AdminPage (staff sign-in and branch list)
├── components/     SlotPicker, BookingDetails, TextField, BranchForm, BranchBookings
├── assets/         capitec-logo.svg (bundled into the build, never hotlinked)
├── validation.ts   Client-side field rules that mirror the server's Bean Validation
└── useFieldValidation.ts   Live validation hook (show on blur/submit, then re-check on every change)
```

### Data model

```
branch (id, code, name, address, city, slot_duration_minutes)
  └── branch_opening_hours (branch_id, day_of_week 1-7, open_time, close_time)   -- no row = closed that day
  └── booking (id, reference, branch_id, appointment_date, start_time, end_time,
               customer_name, customer_email, customer_phone, reason,
               status CONFIRMED|CANCELLED, created_at, cancelled_at, version)

UNIQUE INDEX ux_booking_active_slot ON booking (branch_id, appointment_date, start_time)
  WHERE status = 'CONFIRMED'
```

### Request flow: creating a booking

1. `BookingController` receives the JSON. `@Valid` checks the fields (name, email, phone format, and so on). A failure returns **400**.
2. `BookingService.createBooking` starts a **database transaction** and loads the branch.
3. `BookingRules.requireBookableSlot` checks the date and time. The date must fall between today and 30 days ahead, the branch must be open that day, the time must be on the slot grid, and the slot must not have passed. A failure returns **422**.
4. The service builds a `Booking` with status `CONFIRMED` and a random reference, then runs `saveAndFlush`, which sends the INSERT.
5. If PostgreSQL rejects the INSERT because of `ux_booking_active_slot`, someone already holds that slot. The service throws `SlotUnavailableException` and the API returns **409**.
6. On success the service publishes a `BookingConfirmedEvent` and returns **201** with the booking.
7. **After the transaction commits**, `BookingEmailListener` sends the confirmation email on a background thread.

---

## 6. Key design decisions (and why)

**1. The database prevents double-booking, not the application code.**
A common bug is "check if the slot is free, then insert". Two requests can both pass the check before either one inserts, and that race gets worse with several app instances. Instead, a **partial unique index** on `(branch_id, appointment_date, start_time) WHERE status = 'CONFIRMED'` makes a second confirmed booking for the same slot impossible. The application just inserts and turns the unique violation into a friendly 409. The index is *partial*, so cancelled bookings don't count and a cancelled slot can be booked again. `DoubleBookingConcurrencyTest` proves this works under real concurrency.
*Alternatives considered:* pessimistic locking (`SELECT ... FOR UPDATE`) needs a row to lock, and that row doesn't exist yet. A `synchronized` block in Java only works with one app instance. The unique index is the simplest option that is correct.

**2. Slots are calculated, not stored.**
Each branch has weekly opening hours and a slot length (30 minutes). The free slots for a day are the slot grid minus the confirmed bookings minus the times that have passed. A `time_slot` table would need a job to create rows for every branch, every day, ahead of time. Calculating the slots avoids that, and changing opening hours takes effect immediately.

**3. One customer per slot per branch.**
This keeps the rules and the constraint easy to reason about. To support several consultants per branch, add a `consultant_id` (or a `seat` number) column to the booking and to the unique index.

**4. The email is sent after commit, asynchronously, and on a best-effort basis.**
`@TransactionalEventListener(AFTER_COMMIT)` means no email goes out for a booking that rolled back. `@Async` means a slow or broken mail server can't delay or fail the booking. If sending fails, the error is logged. In production I would use a **transactional outbox** (store the email in the same transaction, and a worker sends and retries it) so no email is ever lost.

**5. Customers find bookings by reference plus email.**
There are no customer accounts in scope, so a booking is found by its reference **and** the email used to book it. A wrong reference and a wrong email give the same 404, so nobody can probe which references exist. Both values go in the POST **body**, not the URL, so personal data stays out of access logs. References are 8 characters drawn from a `SecureRandom` over an alphabet without look-alike characters (no 0/O or 1/I/L), which makes them hard to guess and easy to read out over the phone.

**6. Time is explicit.**
All "today" and "now" decisions use the `Africa/Johannesburg` time zone through an injected `java.time.Clock`. This prevents bugs when the server runs in UTC. Tests also fix the clock, so they never depend on the day they run.

**7. Errors follow one consistent contract.**
Every error is a problem-details JSON. The status codes have distinct meanings: 400 means the input is malformed, 404 means not found, 409 means the slot was taken by someone else, and 422 means the request is valid but breaks a business rule. The frontend shows the `detail` message directly, and on a 409 it reloads the slots.

The frontend also checks the name, email and phone fields itself, using the same rules as the server, so the user gets instant feedback. A field's error appears once the user leaves the field (or submits), and from then on it is re-checked on every keystroke: it disappears as soon as the value is valid and comes back if it becomes invalid again. These checks are only for the user's convenience; the server stays the source of truth.

**8. Flyway owns the schema.**
Flyway creates the schema from versioned SQL files, and Hibernate only *validates* it (`ddl-auto: validate`). Schema changes are reviewed and repeatable, and the constraints are visible in plain SQL.

**9. One deployable unit.**
The Dockerfile builds React, puts it in the Spring Boot jar, and serves everything from one origin. That leaves one container to run and no CORS configuration. The runtime image is a small JRE image running as a non-root user, with a health check.

**10. Tests use a real database.**
The double-booking guarantee lives in PostgreSQL, so the integration tests use **Testcontainers** with real PostgreSQL rather than an in-memory H2 database, which would behave differently.

**11. A small, separate staff area, protected in the most conventional way.**
Everything under `/api/admin/**` needs the `ADMIN` role; everything else stays public (`SecurityConfig`). The staff account is Spring Boot's built-in single user (`spring.security.user.*`), set through `ADMIN_USERNAME` / `ADMIN_PASSWORD`. The browser sends it with **HTTP Basic** on every request, so there is no session or cookie. That also means cross-site request forgery is not possible, so CSRF tokens are switched off. A wrong login returns the usual problem-details JSON **without** a `WWW-Authenticate` header, so the browser doesn't show its own pop-up on top of the page's sign-in form. The page keeps the login in memory only, so a refresh signs you out. The staff code lives in its own `admin` package, which uses the `branch` and `booking` packages but is not used by them.

**12. Staff can't strand a customer's booking by changing the hours.**
Slots are calculated from the opening hours (decision 2), so new hours apply to customers immediately. A change could leave an upcoming booking outside the new hours, or off the new slot grid (for example, 30-minute slots changed to 45). `AdminBranchService.updateBranch` checks every upcoming confirmed booking against the new grid. If any no longer fits, it rejects the whole change with 422 and the transaction rolls back, so nothing is saved. Staff must cancel those bookings first. Opening hours are updated row by row, not deleted and re-inserted, because Hibernate runs INSERTs before DELETEs on flush, and that would break the one-row-per-day unique constraint.

### What I would add for a real production release

- **Single sign-on for staff** through the bank's identity provider (OAuth2 / OpenID Connect) instead of one shared account, with roles per branch, an audit log of changes, and public holidays and one-off closures.
- **Transactional outbox** for guaranteed email or SMS delivery, and appointment reminders.
- **Rate limiting** and bot protection (CAPTCHA) on booking and lookup.
- Public holidays and branch closures, per-branch time zones, and capacity for several consultants.
- Metrics and tracing (Micrometer + OpenTelemetry), structured JSON logs, and secrets from a vault instead of environment variables.
- POPIA compliance: a data retention policy for customer details, and masking personal data in logs.
