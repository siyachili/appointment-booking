package za.co.capitec.booking.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.branch.OpeningHours;
import za.co.capitec.booking.common.BusinessRuleException;
import za.co.capitec.booking.config.AppProperties;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit test (no Spring, no database) for the date and time rules. */
class BookingRulesTest {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");
    // "Now" is Monday 7 December 2026 at 10:00.
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate TUESDAY = TODAY.plusDays(1);
    private static final LocalDate SUNDAY = TODAY.plusDays(6);

    private BookingRules rules;
    private Branch branch;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(ZonedDateTime.of(TODAY, LocalTime.of(10, 0), ZONE).toInstant(), ZONE);
        AppProperties properties = new AppProperties(ZONE, new AppProperties.Booking(30),
                new AppProperties.Notifications(AppProperties.EmailMode.LOG, "test@example.com"));
        rules = new BookingRules(clock, properties);

        branch = new Branch("TST", "Test Branch", "1 Main Road", "Cape Town", 30);
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)) {
            branch.addOpeningHours(new OpeningHours(day, LocalTime.of(8, 0), LocalTime.of(10, 0)));
        }
        branch.addOpeningHours(new OpeningHours(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(9, 15)));
    }

    @Test
    void slotsRunFromOpeningToClosingTime() {
        assertThat(rules.slotsFor(branch, TUESDAY)).containsExactly(
                new TimeSlot(LocalTime.of(8, 0), LocalTime.of(8, 30)),
                new TimeSlot(LocalTime.of(8, 30), LocalTime.of(9, 0)),
                new TimeSlot(LocalTime.of(9, 0), LocalTime.of(9, 30)),
                new TimeSlot(LocalTime.of(9, 30), LocalTime.of(10, 0)));
    }

    @Test
    void lastSlotMustFinishByClosingTime() {
        // Saturday closes at 09:15, so 09:00-09:30 does not fit.
        assertThat(rules.slotsFor(branch, TODAY.plusDays(5)))
                .extracting(TimeSlot::start)
                .containsExactly(LocalTime.of(8, 0), LocalTime.of(8, 30));
    }

    @Test
    void noSlotsWhenBranchIsClosed() {
        assertThat(rules.slotsFor(branch, SUNDAY)).isEmpty();
    }

    @Test
    void acceptsValidSlot() {
        TimeSlot slot = rules.requireBookableSlot(branch, TUESDAY, LocalTime.of(9, 0));
        assertThat(slot).isEqualTo(new TimeSlot(LocalTime.of(9, 0), LocalTime.of(9, 30)));
    }

    @Test
    void rejectsDateInThePast() {
        assertThatThrownBy(() -> rules.requireBookableSlot(branch, TODAY.minusDays(1), LocalTime.of(9, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
    }

    @Test
    void rejectsDateBeyondBookingWindow() {
        assertThatThrownBy(() -> rules.requireDateInBookingWindow(TODAY.plusDays(31)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("30 days");
    }

    @Test
    void acceptsLastDayOfBookingWindow() {
        rules.requireDateInBookingWindow(TODAY.plusDays(30)); // does not throw
    }

    @Test
    void rejectsDayWhenBranchIsClosed() {
        assertThatThrownBy(() -> rules.requireBookableSlot(branch, SUNDAY, LocalTime.of(9, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("closed on Sunday");
    }

    @Test
    void rejectsTimeThatIsNotOnTheSlotGrid() {
        assertThatThrownBy(() -> rules.requireBookableSlot(branch, TUESDAY, LocalTime.of(9, 10)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not a valid appointment time");
    }

    @Test
    void rejectsSlotEarlierToday() {
        assertThatThrownBy(() -> rules.requireBookableSlot(branch, TODAY, LocalTime.of(9, 30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already passed");
    }

    @Test
    void slotStartingRightNowHasStarted() {
        assertThat(rules.hasStarted(TODAY, new TimeSlot(LocalTime.of(10, 0), LocalTime.of(10, 30)))).isTrue();
        assertThat(rules.hasStarted(TODAY, new TimeSlot(LocalTime.of(10, 30), LocalTime.of(11, 0)))).isFalse();
    }
}
