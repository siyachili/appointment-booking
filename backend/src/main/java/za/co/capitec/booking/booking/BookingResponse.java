package za.co.capitec.booking.booking;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record BookingResponse(
        String reference,
        BookingStatus status,
        BranchSummary branch,
        LocalDate date,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String customerName,
        String customerEmail,
        String customerPhone,
        String reason,
        Instant createdAt,
        Instant cancelledAt) {

    public record BranchSummary(Long id, String name, String address, String city) {
    }

    public static BookingResponse from(Booking booking) {
        var branch = booking.getBranch();
        return new BookingResponse(
                booking.getReference(),
                booking.getStatus(),
                new BranchSummary(branch.getId(), branch.getName(), branch.getAddress(), branch.getCity()),
                booking.getAppointmentDate(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getCustomerName(),
                booking.getCustomerEmail(),
                booking.getCustomerPhone(),
                booking.getReason(),
                booking.getCreatedAt(),
                booking.getCancelledAt());
    }
}
