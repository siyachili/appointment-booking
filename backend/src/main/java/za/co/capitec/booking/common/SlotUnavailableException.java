package za.co.capitec.booking.common;

/**
 * The requested slot is already booked. Mapped to HTTP 409 Conflict.
 */
public class SlotUnavailableException extends RuntimeException {

    public SlotUnavailableException() {
        super("This time slot has just been booked by someone else. Please choose another time.");
    }
}
