package za.co.capitec.booking.admin;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * Body of {@code POST /api/admin/branches} (create) and {@code PUT /api/admin/branches/{id}} (replace).
 * {@code openingHours} lists the days the branch is open; a day that is not listed is closed.
 */
public record BranchRequest(
        @NotBlank(message = "Please enter a branch code.")
        @Pattern(regexp = "^[A-Z0-9-]{2,20}$",
                message = "Code must be 2 to 20 capital letters, digits or hyphens, e.g. CPT-CBD.")
        String code,

        @NotBlank(message = "Please enter the branch name.")
        @Size(max = 100, message = "Name must be at most 100 characters.")
        String name,

        @NotBlank(message = "Please enter the street address.")
        @Size(max = 255, message = "Address must be at most 255 characters.")
        String address,

        @NotBlank(message = "Please enter the city.")
        @Size(max = 100, message = "City must be at most 100 characters.")
        String city,

        @NotNull(message = "Please enter the appointment length.")
        @Min(value = 5, message = "Appointments must be at least 5 minutes.")
        @Max(value = 240, message = "Appointments can be at most 240 minutes.")
        Integer slotDurationMinutes,

        @NotNull(message = "Please give the opening hours.")
        List<@Valid @NotNull OpeningHoursRequest> openingHours) {

    public record OpeningHoursRequest(
            @NotNull(message = "Please choose a day.") DayOfWeek dayOfWeek,
            @NotNull(message = "Please enter an opening time.") LocalTime openTime,
            @NotNull(message = "Please enter a closing time.") LocalTime closeTime) {

        /** Cross-field rule; reported as the field {@code openingHours[i].closeAfterOpen}. */
        @JsonIgnore
        @AssertTrue(message = "Closing time must be after opening time.")
        public boolean isCloseAfterOpen() {
            return openTime == null || closeTime == null || closeTime.isAfter(openTime);
        }
    }

    /** Reported as the field {@code oneEntryPerDay}. */
    @JsonIgnore
    @AssertTrue(message = "Each day can only appear once in the opening hours.")
    public boolean isOneEntryPerDay() {
        if (openingHours == null) {
            return true;
        }
        List<DayOfWeek> days = openingHours.stream().filter(Objects::nonNull).map(OpeningHoursRequest::dayOfWeek).toList();
        return days.stream().distinct().count() == days.size();
    }
}
