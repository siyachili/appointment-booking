package za.co.capitec.booking.common;

/**
 * The request is well-formed but breaks a business rule (e.g. date in the past, branch closed).
 * Mapped to HTTP 422 Unprocessable Content.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
