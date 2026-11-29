package za.co.capitec.booking.admin;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import za.co.capitec.booking.TestcontainersConfig;

import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The staff API against a real PostgreSQL. "Now" is Monday 2026-12-07 10:00 (see {@link TestcontainersConfig}).
 * Each test creates its own branch, so the seeded branches used by other tests are never changed.
 * The staff login is the default from application.yml: admin / admin.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class AdminBranchApiIntegrationTest {

    private static final String TUESDAY = "2026-12-08";
    private static final AtomicInteger CODES = new AtomicInteger();

    /** Monday to Friday 08:00-17:00, closed at weekends. */
    private static final String WEEKDAY_HOURS = """
            [{"dayOfWeek": "MONDAY", "openTime": "08:00", "closeTime": "17:00"},
             {"dayOfWeek": "TUESDAY", "openTime": "08:00", "closeTime": "17:00"},
             {"dayOfWeek": "WEDNESDAY", "openTime": "08:00", "closeTime": "17:00"},
             {"dayOfWeek": "THURSDAY", "openTime": "08:00", "closeTime": "17:00"},
             {"dayOfWeek": "FRIDAY", "openTime": "08:00", "closeTime": "17:00"}]""";

    @Autowired
    private MockMvc mvc;

    @Test
    void adminEndpointsNeedTheStaffLogin() throws Exception {
        mvc.perform(get("/api/admin/branches"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                // No browser login pop-up: the admin page has its own sign-in form.
                .andExpect(header().doesNotExist("WWW-Authenticate"));

        mvc.perform(get("/api/admin/branches").with(httpBasic("admin", "wrong-password")))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/admin/branches").contentType(MediaType.APPLICATION_JSON)
                        .content(branchJson(newCode(), "Bellville", 30, WEEKDAY_HOURS)))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/admin/branches").with(httpBasic("admin", "admin")))
                .andExpect(status().isOk());
    }

    @Test
    void customerEndpointsStayPublic() throws Exception {
        mvc.perform(get("/api/branches")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void createsBranchThatCustomersCanBookAtStraightAway() throws Exception {
        String code = newCode();
        long id = createBranch(code, WEEKDAY_HOURS);

        mvc.perform(get("/api/branches"))
                .andExpect(jsonPath("$[*].code", hasItem(code)));
        mvc.perform(get("/api/branches/{id}/slots", id).param("date", TUESDAY))
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.slots.length()").value(18));
    }

    @Test
    void rejectsDuplicateBranchCodeWith409() throws Exception {
        admin(post("/api/admin/branches"), branchJson("CPT-CBD", "Copy", 30, WEEKDAY_HOURS))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Another branch already uses the code CPT-CBD."));
    }

    @Test
    void invalidBranchReturns400WithFieldErrors() throws Exception {
        String badHours = """
                [{"dayOfWeek": "MONDAY", "openTime": "17:00", "closeTime": "08:00"},
                 {"dayOfWeek": "TUESDAY", "openTime": "08:00", "closeTime": "17:00"},
                 {"dayOfWeek": "TUESDAY", "openTime": "09:00", "closeTime": "12:00"}]""";
        admin(post("/api/admin/branches"), """
                        {"code": "bad code", "name": "", "address": "1 Main Road", "city": "Paarl",
                         "slotDurationMinutes": 2, "openingHours": %s}""".formatted(badHours))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.slotDurationMinutes").exists())
                .andExpect(jsonPath("$.errors['openingHours[0].closeAfterOpen']").exists())
                .andExpect(jsonPath("$.errors.oneEntryPerDay").exists());
    }

    @Test
    void updatesDetailsAndOpeningHours() throws Exception {
        long id = createBranch(newCode(), WEEKDAY_HOURS);
        String tuesdayMorningOnly = """
                [{"dayOfWeek": "TUESDAY", "openTime": "09:00", "closeTime": "12:00"},
                 {"dayOfWeek": "SATURDAY", "openTime": "08:00", "closeTime": "13:00"}]""";

        admin(put("/api/admin/branches/{id}", id), branchJson(newCode(), "Renamed", 60, tuesdayMorningOnly))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.slotDurationMinutes").value(60))
                .andExpect(jsonPath("$.openingHours.length()").value(2))
                .andExpect(jsonPath("$.openingHours[0].dayOfWeek").value("TUESDAY"))
                .andExpect(jsonPath("$.openingHours[0].openTime").value("09:00"));

        // The new hours apply to customers immediately: 09:00-12:00 in 60-minute slots.
        mvc.perform(get("/api/branches/{id}/slots", id).param("date", TUESDAY))
                .andExpect(jsonPath("$.slots.length()").value(3))
                .andExpect(jsonPath("$.slots[0].startTime").value("09:00"));
        mvc.perform(get("/api/branches/{id}/slots", id).param("date", "2026-12-09"))
                .andExpect(jsonPath("$.open").value(false));
    }

    @Test
    void refusesHoursThatWouldStrandAnUpcomingBooking() throws Exception {
        String code = newCode();
        long id = createBranch(code, WEEKDAY_HOURS);
        book(id, "15:00").andExpect(status().isCreated());

        String closingAtNoonOnTuesday = WEEKDAY_HOURS.replace(
                "{\"dayOfWeek\": \"TUESDAY\", \"openTime\": \"08:00\", \"closeTime\": \"17:00\"}",
                "{\"dayOfWeek\": \"TUESDAY\", \"openTime\": \"08:00\", \"closeTime\": \"12:00\"}");
        admin(put("/api/admin/branches/{id}", id), branchJson(code, "Bellville", 30, closingAtNoonOnTuesday))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "These hours do not fit 1 upcoming booking(s), the first on 2026-12-08 at 15:00. "
                                + "Cancel those bookings first, or keep hours that include them."));

        // Changing the appointment length would also move the slot grid off the booking.
        admin(put("/api/admin/branches/{id}", id), branchJson(code, "Bellville", 45, WEEKDAY_HOURS))
                .andExpect(status().isUnprocessableContent());

        // Nothing was saved, so the booked slot is still there.
        mvc.perform(get("/api/branches/{id}", id))
                .andExpect(jsonPath("$.slotDurationMinutes").value(30))
                .andExpect(jsonPath("$.openingHours[1].closeTime").value("17:00"));

        // A change that keeps the booking on the grid is fine.
        admin(put("/api/admin/branches/{id}", id), branchJson(code, "Bellville Mall", 30, WEEKDAY_HOURS))
                .andExpect(status().isOk());
    }

    @Test
    void listsBookingsForABranchAndDay() throws Exception {
        long id = createBranch(newCode(), WEEKDAY_HOURS);
        book(id, "10:00").andExpect(status().isCreated());
        book(id, "08:30").andExpect(status().isCreated());

        mvc.perform(get("/api/admin/branches/{id}/bookings", id).param("date", TUESDAY).with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].startTime").value("08:30"))
                .andExpect(jsonPath("$[1].startTime").value("10:00"))
                .andExpect(jsonPath("$[0].customerEmail").value("customer@example.com"));

        mvc.perform(get("/api/admin/branches/{id}/bookings", id).param("date", TUESDAY))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/branches/999999/bookings").param("date", TUESDAY).with(httpBasic("admin", "admin")))
                .andExpect(status().isNotFound());
    }

    private static String newCode() {
        return "TST-" + CODES.incrementAndGet();
    }

    private static String branchJson(String code, String name, int slotMinutes, String openingHours) {
        return """
                {"code": "%s", "name": "%s", "address": "1 Voortrekker Road", "city": "Bellville",
                 "slotDurationMinutes": %d, "openingHours": %s}""".formatted(code, name, slotMinutes, openingHours);
    }

    /** Sends a JSON body with the staff login. */
    private ResultActions admin(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.with(httpBasic("admin", "admin")).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createBranch(String code, String openingHours) throws Exception {
        String json = admin(post("/api/admin/branches"), branchJson(code, "Bellville", 30, openingHours))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions book(long branchId, String time) throws Exception {
        return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                {"branchId": %d, "date": "%s", "startTime": "%s",
                 "customerName": "Test Customer", "customerEmail": "customer@example.com"}
                """.formatted(branchId, TUESDAY, time)));
    }
}
