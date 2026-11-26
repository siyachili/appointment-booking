package za.co.capitec.booking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables {@code @Async} so confirmation emails are sent on a background thread
 * and never slow down (or fail) the booking request itself.
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
