package za.co.capitec.booking.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * Typed view of the {@code app.*} settings in application.yml.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotNull ZoneId timeZone,
        @NotNull Booking booking,
        @NotNull Notifications notifications) {

    public record Booking(@Min(1) int maxDaysAhead) {
    }

    public record Notifications(@NotNull EmailMode emailMode, @NotBlank String fromAddress) {
    }

    public enum EmailMode {
        /** Write emails to the log only. */
        LOG,
        /** Send emails over SMTP. */
        SMTP
    }
}
