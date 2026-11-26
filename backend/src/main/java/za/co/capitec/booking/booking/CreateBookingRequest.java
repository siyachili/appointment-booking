package za.co.capitec.booking.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** Body of {@code POST /api/bookings}. Field rules are checked by Bean Validation before the service runs. */
public record CreateBookingRequest(
        @NotNull(message = "Please choose a branch.")
        Long branchId,

        @NotNull(message = "Please choose a date.")
        LocalDate date,

        @NotNull(message = "Please choose a time.")
        LocalTime startTime,

        @NotBlank(message = "Please enter your name.")
        @Size(max = 100, message = "Name must be at most 100 characters.")
        String customerName,

        @NotBlank(message = "Please enter your email address.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 254, message = "Email must be at most 254 characters.")
        String customerEmail,

        @Pattern(regexp = "^(\\+27|0)[0-9]{9}$", message = "Please enter a valid South African phone number, e.g. 0821234567.")
        String customerPhone,

        @Size(max = 500, message = "Reason must be at most 500 characters.")
        String reason) {
}
