package za.co.capitec.booking.branch;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

public record BranchResponse(
        Long id,
        String code,
        String name,
        String address,
        String city,
        int slotDurationMinutes,
        List<OpeningHoursResponse> openingHours) {

    public record OpeningHoursResponse(
            DayOfWeek dayOfWeek,
            @JsonFormat(pattern = "HH:mm") LocalTime openTime,
            @JsonFormat(pattern = "HH:mm") LocalTime closeTime) {
    }

    public static BranchResponse from(Branch branch) {
        List<OpeningHoursResponse> hours = branch.getOpeningHours().stream()
                .sorted(Comparator.comparing(OpeningHours::getDayOfWeek))
                .map(h -> new OpeningHoursResponse(h.getDayOfWeek(), h.getOpenTime(), h.getCloseTime()))
                .toList();
        return new BranchResponse(branch.getId(), branch.getCode(), branch.getName(), branch.getAddress(),
                branch.getCity(), branch.getSlotDurationMinutes(), hours);
    }
}
