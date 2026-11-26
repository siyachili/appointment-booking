package za.co.capitec.booking.booking;

/** Published when a booking is cancelled. Handled after the transaction commits (see notification package). */
public record BookingCancelledEvent(BookingResponse booking) {
}
