-- Branches customers can book an appointment at.
CREATE TABLE branch
(
    id                    BIGSERIAL PRIMARY KEY,
    code                  VARCHAR(20)  NOT NULL UNIQUE,
    name                  VARCHAR(100) NOT NULL,
    address               VARCHAR(255) NOT NULL,
    city                  VARCHAR(100) NOT NULL,
    slot_duration_minutes INTEGER      NOT NULL DEFAULT 30,
    CONSTRAINT ck_branch_slot_duration CHECK (slot_duration_minutes BETWEEN 5 AND 240)
);

-- Weekly trading hours. A day with no row means the branch is closed that day.
-- day_of_week follows ISO-8601: 1 = Monday ... 7 = Sunday (same as java.time.DayOfWeek).
CREATE TABLE branch_opening_hours
(
    id          BIGSERIAL PRIMARY KEY,
    branch_id   BIGINT   NOT NULL REFERENCES branch (id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL,
    open_time   TIME     NOT NULL,
    close_time  TIME     NOT NULL,
    CONSTRAINT uq_opening_hours_branch_day UNIQUE (branch_id, day_of_week),
    CONSTRAINT ck_opening_hours_day CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT ck_opening_hours_range CHECK (open_time < close_time)
);

CREATE TABLE booking
(
    id               BIGSERIAL PRIMARY KEY,
    reference        VARCHAR(12)  NOT NULL UNIQUE,
    branch_id        BIGINT       NOT NULL REFERENCES branch (id),
    appointment_date DATE         NOT NULL,
    start_time       TIME         NOT NULL,
    end_time         TIME         NOT NULL,
    customer_name    VARCHAR(100) NOT NULL,
    customer_email   VARCHAR(254) NOT NULL,
    customer_phone   VARCHAR(20),
    reason           VARCHAR(500),
    status           VARCHAR(20)  NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL,
    cancelled_at     TIMESTAMPTZ,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_booking_status CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    CONSTRAINT ck_booking_time_range CHECK (start_time < end_time)
);

-- The double-booking guard. At most ONE confirmed booking may exist per branch, date and start time.
-- It is a *partial* unique index, so a cancelled booking no longer blocks the slot and it can be re-booked.
-- Because the database enforces this, two concurrent requests for the same slot can never both succeed:
-- the second INSERT fails with a unique violation, which the API turns into HTTP 409 Conflict.
CREATE UNIQUE INDEX ux_booking_active_slot
    ON booking (branch_id, appointment_date, start_time)
    WHERE status = 'CONFIRMED';

-- Speeds up "which slots are taken on this day at this branch?" (the availability query).
CREATE INDEX ix_booking_branch_date ON booking (branch_id, appointment_date);
