package za.co.capitec.booking.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import za.co.capitec.booking.TestcontainersConfig;
import za.co.capitec.booking.notification.EmailService;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of the REST API against a real PostgreSQL database.
 * "Now" is fixed at Monday 2026-12-07 10:00 (see {@link TestcontainersConfig}); bookings are made for Tuesday.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class BookingApiIntegrationTest {

    private static final String TUESDAY = "2026-12-08";
    private static final long CAPE_TOWN = 1L; // seeded by V2__seed_branches.sql

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BookingRepository bookingRepository;

    @MockitoSpyBean
    private EmailService emailService;

    @BeforeEach
    void cleanDatabase() {
        bookingRepository.deleteAll();
    }

    @Test
    void listsSeededBranches() throws Exception {
        mvc.perform(get("/api/branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[*].name", hasItem("Cape Town CBD")));
    }

    @Test
    void unknownBranchReturns404() throws Exception {
        mvc.perform(get("/api/branches/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not found"));
    }

    @Test
    void createsBookingAndSendsConfirmationEmail() throws Exception {
        book("09:00", "thandi@example.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").isString())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.branch.name").value("Cape Town CBD"))
                .andExpect(jsonPath("$.date").value(TUESDAY))
                .andExpect(jsonPath("$.startTime").value("09:00"))
                .andExpect(jsonPath("$.endTime").value("09:30"));

        verify(emailService, timeout(2000)).sendBookingConfirmation(any());
    }

    @Test
    void rejectsSecondBookingForSameSlotWith409() throws Exception {
        book("09:00", "first@example.com").andExpect(status().isCreated());

        book("09:00", "second@example.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Slot unavailable"));

        verify(emailService, timeout(2000).times(1)).sendBookingConfirmation(any());
    }

    @Test
    void sameTimeAtDifferentBranchIsAllowed() throws Exception {
        book("09:00", "first@example.com").andExpect(status().isCreated());
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"branchId": 2, "date": "%s", "startTime": "09:00",
                         "customerName": "Sipho", "customerEmail": "sipho@example.com"}
                        """.formatted(TUESDAY)))
                .andExpect(status().isCreated());
    }

    @Test
    void slotsShowBookedSlotAsUnavailable() throws Exception {
        book("09:00", "thandi@example.com").andExpect(status().isCreated());

        mvc.perform(get("/api/branches/{id}/slots", CAPE_TOWN).param("date", TUESDAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.slots[0].startTime").value("08:00"))
                .andExpect(jsonPath("$.slots[0].available").value(true))
                .andExpect(jsonPath("$.slots[?(@.startTime == '09:00')].available").value(false))
                .andExpect(jsonPath("$.slots.length()").value(18)); // 08:00-17:00 in 30-minute slots
    }

    @Test
    void slotsForSundayShowBranchClosed() throws Exception {
        mvc.perform(get("/api/branches/{id}/slots", CAPE_TOWN).param("date", "2026-12-13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(false))
                .andExpect(jsonPath("$.slots.length()").value(0));
    }

    @Test
    void invalidRequestReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"branchId": 1, "date": "%s", "startTime": "09:00",
                         "customerName": "", "customerEmail": "not-an-email", "customerPhone": "123"}
                        """.formatted(TUESDAY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerName").exists())
                .andExpect(jsonPath("$.errors.customerEmail").exists())
                .andExpect(jsonPath("$.errors.customerPhone").exists());
    }

    @Test
    void bookingInThePastReturns422() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"branchId": 1, "date": "2026-12-07", "startTime": "09:00",
                         "customerName": "Thandi", "customerEmail": "thandi@example.com"}
                        """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("This time slot has already passed."));
    }

    @Test
    void customerCanLookUpBookingWithReferenceAndEmail() throws Exception {
        String reference = createdReference("10:00", "Thandi@Example.com");

        lookup(reference.toLowerCase(), "thandi@example.com")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value(reference));
        lookup(reference, "someone-else@example.com")
                .andExpect(status().isNotFound());
    }

    @Test
    void cancellingFreesTheSlotForSomeoneElse() throws Exception {
        String reference = createdReference("11:00", "thandi@example.com");

        mvc.perform(post("/api/bookings/{ref}/cancel", reference).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"thandi@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        verify(emailService, timeout(2000)).sendCancellationNotice(any());

        book("11:00", "sipho@example.com").andExpect(status().isCreated());
    }

    @Test
    void cancellingTwiceReturns422() throws Exception {
        String reference = createdReference("12:00", "thandi@example.com");
        String body = "{\"email\": \"thandi@example.com\"}";
        mvc.perform(post("/api/bookings/{ref}/cancel", reference).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(post("/api/bookings/{ref}/cancel", reference).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void noEmailWhenBookingFails() throws Exception {
        book("09:10", "thandi@example.com").andExpect(status().isUnprocessableContent());
        verify(emailService, never()).sendBookingConfirmation(any());
    }

    private ResultActions book(String time, String email) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                {"branchId": %d, "date": "%s", "startTime": "%s",
                 "customerName": "Test Customer", "customerEmail": "%s", "customerPhone": "0821234567"}
                """.formatted(CAPE_TOWN, TUESDAY, time, email)));
    }

    private String createdReference(String time, String email) throws Exception {
        String json = book(time, email).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(json, "$.reference");
    }

    private ResultActions lookup(String reference, String email) throws Exception {
        return mvc.perform(post("/api/bookings/lookup").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reference\": \"%s\", \"email\": \"%s\"}".formatted(reference, email)));
    }
}
