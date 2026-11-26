package za.co.capitec.booking;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Shared setup for integration tests:
 * <ul>
 *   <li>a real PostgreSQL in Docker (Testcontainers), so the unique index and transactions behave exactly as
 *       in production. {@code @ServiceConnection} points the app's datasource at it automatically;</li>
 *   <li>a fixed clock: "now" is always Monday 7 December 2026, 10:00 in Johannesburg.</li>
 * </ul>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    public static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");
    public static final ZonedDateTime NOW = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, ZONE);

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:16-alpine");
    }

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW.toInstant(), ZONE);
    }
}
