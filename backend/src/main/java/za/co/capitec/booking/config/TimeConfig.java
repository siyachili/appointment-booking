package za.co.capitec.booking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Exposes a {@link Clock} bean so that code never calls {@code LocalDate.now()} directly.
 * Tests replace it with a fixed clock, which makes date/time rules deterministic.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock(AppProperties properties) {
        return Clock.system(properties.timeZone());
    }
}
