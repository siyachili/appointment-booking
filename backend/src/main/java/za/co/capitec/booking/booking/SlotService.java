package za.co.capitec.booking.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.branch.BranchService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

/**
 * Works out which slots at a branch are free on a day:
 * every slot on the branch's grid, minus slots that already have a confirmed booking, minus slots in the past.
 * Slots are calculated from opening hours rather than stored as rows, so there is no slot table to keep in sync.
 */
@Service
@Transactional(readOnly = true)
public class SlotService {

    private final BranchService branchService;
    private final BookingRepository bookingRepository;
    private final BookingRules bookingRules;

    public SlotService(BranchService branchService, BookingRepository bookingRepository, BookingRules bookingRules) {
        this.branchService = branchService;
        this.bookingRepository = bookingRepository;
        this.bookingRules = bookingRules;
    }

    public DaySlotsResponse getSlots(Long branchId, LocalDate date) {
        Branch branch = branchService.getBranch(branchId);
        bookingRules.requireDateInBookingWindow(date);

        List<TimeSlot> slots = bookingRules.slotsFor(branch, date);
        if (slots.isEmpty()) {
            return new DaySlotsResponse(branchId, date, false, List.of());
        }

        Set<LocalTime> taken = bookingRepository.findBookedStartTimes(branchId, date);
        List<DaySlotsResponse.SlotResponse> result = slots.stream()
                .map(slot -> new DaySlotsResponse.SlotResponse(
                        slot.start(),
                        slot.end(),
                        !taken.contains(slot.start()) && !bookingRules.hasStarted(date, slot)))
                .toList();
        return new DaySlotsResponse(branchId, date, true, result);
    }
}
