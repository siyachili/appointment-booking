package za.co.capitec.booking.booking;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Availability for one branch on one day. {@code open = false} means the branch is closed that day. */
public record DaySlotsResponse(Long branchId, LocalDate date, boolean open, List<SlotResponse> slots) {

    public record SlotResponse(
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            @JsonFormat(pattern = "HH:mm") LocalTime endTime,
            boolean available) {
    }
}
