package za.co.capitec.booking.common;

/**
 * The request clashes with data that already exists (e.g. a branch code that is taken). Mapped to HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
