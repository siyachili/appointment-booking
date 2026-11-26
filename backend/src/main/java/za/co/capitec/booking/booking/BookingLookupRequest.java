package za.co.capitec.booking.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Identifies a customer's booking. The reference alone is not enough: the email must match too,
 * so a guessed reference does not reveal someone else's details.
 * Sent in a POST body (not the URL) so personal data does not end up in access logs.
 */
public record BookingLookupRequest(
        @NotBlank(message = "Please enter your booking reference.") String reference,
        @NotBlank(message = "Please enter your email address.") @Email(message = "Please enter a valid email address.") String email) {
}
