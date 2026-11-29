package za.co.capitec.booking.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.capitec.booking.booking.Booking;
import za.co.capitec.booking.booking.BookingRepository;
import za.co.capitec.booking.booking.BookingResponse;
import za.co.capitec.booking.booking.BookingRules;
import za.co.capitec.booking.booking.TimeSlot;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.branch.BranchRepository;
import za.co.capitec.booking.branch.BranchResponse;
import za.co.capitec.booking.branch.BranchService;
import za.co.capitec.booking.branch.OpeningHours;
import za.co.capitec.booking.common.BusinessRuleException;
import za.co.capitec.booking.common.ConflictException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Staff use cases: create and change branches and their opening hours, and see a branch's bookings.
 */
@Service
public class AdminBranchService {

    private static final Logger log = LoggerFactory.getLogger(AdminBranchService.class);

    private final BranchRepository branchRepository;
    private final BranchService branchService;
    private final BookingRepository bookingRepository;
    private final BookingRules bookingRules;
    private final Clock clock;

    public AdminBranchService(BranchRepository branchRepository, BranchService branchService,
                              BookingRepository bookingRepository, BookingRules bookingRules, Clock clock) {
        this.branchRepository = branchRepository;
        this.branchService = branchService;
        this.bookingRepository = bookingRepository;
        this.bookingRules = bookingRules;
        this.clock = clock;
    }

    @Transactional
    public BranchResponse createBranch(BranchRequest request) {
        requireCodeNotTaken(request.code(), null);
        Branch branch = new Branch(request.code(), request.name().trim(), request.address().trim(),
                request.city().trim(), request.slotDurationMinutes());
        branch.replaceOpeningHours(toOpeningHours(request));
        branchRepository.save(branch);
        log.info("Branch {} ({}) created", branch.getId(), branch.getCode());
        return BranchResponse.from(branch);
    }

    /**
     * Replaces a branch's details and weekly hours.
     * <p>
     * Existing bookings are never moved or cancelled silently. If the new hours or appointment length would leave
     * an upcoming confirmed booking off the new slot grid (closed that day, outside the hours, or no longer on a
     * slot boundary), the whole change is rejected with 422 and staff must deal with those bookings first.
     */
    @Transactional
    public BranchResponse updateBranch(Long id, BranchRequest request) {
        Branch branch = branchService.getBranch(id);
        requireCodeNotTaken(request.code(), id);
        // Load the bookings before changing the branch, so the query does not flush half-made changes.
        List<Booking> upcoming = bookingRepository.findConfirmedFrom(id, LocalDate.now(clock)).stream()
                .filter(b -> !bookingRules.hasStarted(b.getAppointmentDate(), slotOf(b)))
                .toList();

        branch.updateDetails(request.code(), request.name().trim(), request.address().trim(),
                request.city().trim(), request.slotDurationMinutes());
        branch.replaceOpeningHours(toOpeningHours(request));

        List<Booking> noLongerFit = upcoming.stream()
                .filter(b -> !bookingRules.slotsFor(branch, b.getAppointmentDate()).contains(slotOf(b)))
                .toList();
        if (!noLongerFit.isEmpty()) {
            // Throwing rolls the transaction back, so none of the changes above are saved.
            Booking first = noLongerFit.getFirst();
            throw new BusinessRuleException(("These hours do not fit %d upcoming booking(s), the first on %s at %s. "
                    + "Cancel those bookings first, or keep hours that include them.")
                    .formatted(noLongerFit.size(), first.getAppointmentDate(), first.getStartTime()));
        }
        // No save() needed: the branch is a managed entity, so JPA writes the changes on commit.
        log.info("Branch {} ({}) updated", branch.getId(), branch.getCode());
        return BranchResponse.from(branch);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> bookingsOn(Long branchId, LocalDate date) {
        branchService.getBranch(branchId); // 404 for an unknown branch rather than an empty list
        return bookingRepository.findByBranchIdAndAppointmentDateOrderByStartTimeAsc(branchId, date).stream()
                .map(BookingResponse::from)
                .toList();
    }

    private void requireCodeNotTaken(String code, Long ownId) {
        branchRepository.findByCode(code)
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new ConflictException("Another branch already uses the code %s.".formatted(code));
                });
    }

    private static List<OpeningHours> toOpeningHours(BranchRequest request) {
        return request.openingHours().stream()
                .map(h -> new OpeningHours(h.dayOfWeek(), h.openTime(), h.closeTime()))
                .toList();
    }

    private static TimeSlot slotOf(Booking booking) {
        return new TimeSlot(booking.getStartTime(), booking.getEndTime());
    }
}
