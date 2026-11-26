package za.co.capitec.booking.booking;

import org.springframework.stereotype.Component;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.branch.OpeningHours;
import za.co.capitec.booking.common.BusinessRuleException;
import za.co.capitec.booking.config.AppProperties;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The business rules for *when* an appointment can be booked, kept in one place:
 * <ul>
 *   <li>only from today up to {@code app.booking.max-days-ahead} days ahead;</li>
 *   <li>only on days the branch is open;</li>
 *   <li>only at a start time on the branch's slot grid (e.g. every 30 min from opening time);</li>
 *   <li>never at a time that has already passed.</li>
 * </ul>
 * Whether a slot is already <em>taken</em> is NOT checked here: the database's unique index decides that.
 */
@Component
public class BookingRules {

    private final Clock clock;
    private final int maxDaysAhead;

    public BookingRules(Clock clock, AppProperties properties) {
        this.clock = clock;
        this.maxDaysAhead = properties.booking().maxDaysAhead();
    }

    public void requireDateInBookingWindow(LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new BusinessRuleException("Appointments cannot be booked in the past.");
        }
        if (date.isAfter(today.plusDays(maxDaysAhead))) {
            throw new BusinessRuleException(
                    "Appointments can only be booked up to %d days in advance.".formatted(maxDaysAhead));
        }
    }

    /** All slots on the branch's grid for the date (empty if the branch is closed that day). */
    public List<TimeSlot> slotsFor(Branch branch, LocalDate date) {
        Optional<OpeningHours> hours = branch.openingHoursOn(date.getDayOfWeek());
        if (hours.isEmpty()) {
            return List.of();
        }
        int openMinute = toMinuteOfDay(hours.get().getOpenTime());
        int closeMinute = toMinuteOfDay(hours.get().getCloseTime());
        int duration = branch.getSlotDurationMinutes();

        // Slots start at opening time and repeat every `duration` minutes; the last one must end by closing time.
        List<TimeSlot> slots = new ArrayList<>();
        for (int start = openMinute; start + duration <= closeMinute; start += duration) {
            slots.add(new TimeSlot(fromMinuteOfDay(start), fromMinuteOfDay(start + duration)));
        }
        return slots;
    }

    private static int toMinuteOfDay(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    private static LocalTime fromMinuteOfDay(int minute) {
        return LocalTime.of(minute / 60, minute % 60);
    }

    public boolean hasStarted(LocalDate date, TimeSlot slot) {
        return !LocalDateTime.of(date, slot.start()).isAfter(LocalDateTime.now(clock));
    }

    /** Validates the requested date and start time and returns the matching slot. */
    public TimeSlot requireBookableSlot(Branch branch, LocalDate date, LocalTime startTime) {
        requireDateInBookingWindow(date);
        List<TimeSlot> slots = slotsFor(branch, date);
        if (slots.isEmpty()) {
            throw new BusinessRuleException("The %s branch is closed on %s.".formatted(
                    branch.getName(), date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH)));
        }
        TimeSlot slot = slots.stream()
                .filter(s -> s.start().equals(startTime))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(
                        "%s is not a valid appointment time at this branch.".formatted(startTime)));
        if (hasStarted(date, slot)) {
            throw new BusinessRuleException("This time slot has already passed.");
        }
        return slot;
    }
}
