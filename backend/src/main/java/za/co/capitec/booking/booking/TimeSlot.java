package za.co.capitec.booking.booking;

import java.time.LocalTime;

/** A bookable period on a given day, e.g. 09:00 - 09:30. */
public record TimeSlot(LocalTime start, LocalTime end) {
}
