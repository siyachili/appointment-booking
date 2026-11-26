package za.co.capitec.booking.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import za.co.capitec.booking.TestcontainersConfig;
import za.co.capitec.booking.common.SlotUnavailableException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The key guarantee of the system: when many customers try to book the same slot at the same moment,
 * exactly one succeeds. Runs real concurrent transactions against PostgreSQL.
 */
@SpringBootTest
@Import(TestcontainersConfig.class)
class DoubleBookingConcurrencyTest {

    private static final int CUSTOMERS = 20;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @BeforeEach
    void cleanDatabase() {
        bookingRepository.deleteAll();
    }

    @Test
    void onlyOneOfManySimultaneousRequestsForTheSameSlotSucceeds() throws Exception {
        CountDownLatch startingGun = new CountDownLatch(1);
        List<Future<Outcome>> results = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(CUSTOMERS)) {
            for (int i = 0; i < CUSTOMERS; i++) {
                String email = "customer" + i + "@example.com";
                results.add(pool.submit(() -> {
                    startingGun.await(); // all threads fire at the same moment
                    try {
                        bookingService.createBooking(new CreateBookingRequest(1L, LocalDate.of(2026, 12, 8),
                                LocalTime.of(14, 0), "Customer", email, null, null));
                        return Outcome.BOOKED;
                    } catch (SlotUnavailableException e) {
                        return Outcome.REJECTED;
                    }
                }));
            }
            startingGun.countDown();
        }

        List<Outcome> outcomes = new ArrayList<>();
        for (Future<Outcome> result : results) {
            outcomes.add(result.get());
        }
        assertThat(outcomes).filteredOn(o -> o == Outcome.BOOKED).hasSize(1);
        assertThat(outcomes).filteredOn(o -> o == Outcome.REJECTED).hasSize(CUSTOMERS - 1);
        assertThat(bookingRepository.count()).isEqualTo(1);
    }

    private enum Outcome { BOOKED, REJECTED }
}
