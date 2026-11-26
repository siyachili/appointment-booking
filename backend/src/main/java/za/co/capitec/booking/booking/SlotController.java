package za.co.capitec.booking.booking;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    /** Example: {@code GET /api/branches/1/slots?date=2026-12-01} */
    @GetMapping("/api/branches/{branchId}/slots")
    public DaySlotsResponse slots(@PathVariable Long branchId,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getSlots(branchId, date);
    }
}
