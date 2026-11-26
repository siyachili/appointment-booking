package za.co.capitec.booking.booking;

/** Published when a booking is created. Handled after the transaction commits (see notification package). */
public record BookingConfirmedEvent(BookingResponse booking) {
}
