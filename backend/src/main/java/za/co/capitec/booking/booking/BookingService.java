package za.co.capitec.booking.booking;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.branch.BranchService;
import za.co.capitec.booking.common.BusinessRuleException;
import za.co.capitec.booking.common.NotFoundException;
import za.co.capitec.booking.common.SlotUnavailableException;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class BookingService {

    /** Name of the partial unique index in V1__create_schema.sql that prevents double-booking. */
    static final String ACTIVE_SLOT_CONSTRAINT = "ux_booking_active_slot";

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BranchService branchService;
    private final BookingRepository bookingRepository;
    private final BookingRules bookingRules;
    private final BookingReferenceGenerator referenceGenerator;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public BookingService(BranchService branchService, BookingRepository bookingRepository,
                          BookingRules bookingRules, BookingReferenceGenerator referenceGenerator,
                          ApplicationEventPublisher events, Clock clock) {
        this.branchService = branchService;
        this.bookingRepository = bookingRepository;
        this.bookingRules = bookingRules;
        this.referenceGenerator = referenceGenerator;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Books a slot.
     * <p>
     * How double-booking is prevented: we do NOT "check if free, then insert" (two requests could both pass the
     * check before either inserts). Instead we simply insert, and the database's unique index on
     * (branch, date, start time) for confirmed bookings rejects the second insert. We translate that rejection
     * into {@link SlotUnavailableException} (HTTP 409). This is correct even with many app instances.
     */
    @Transactional
    public BookingResponse createBooking(CreateBookingRequest request) {
        Branch branch = branchService.getBranch(request.branchId());
        TimeSlot slot = bookingRules.requireBookableSlot(branch, request.date(), request.startTime());

        Booking booking = Booking.confirmed(
                referenceGenerator.next(),
                branch,
                request.date(),
                slot,
                request.customerName().trim(),
                normaliseEmail(request.customerEmail()),
                blankToNull(request.customerPhone()),
                blankToNull(request.reason()),
                Instant.now(clock));

        try {
            // saveAndFlush sends the INSERT now (not at commit), so a unique violation surfaces here.
            bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException ex) {
            if (violates(ex, ACTIVE_SLOT_CONSTRAINT)) {
                log.info("Slot {} {} at branch {} was already taken", request.date(), slot.start(), branch.getId());
                throw new SlotUnavailableException();
            }
            throw ex;
        }

        BookingResponse response = BookingResponse.from(booking);
        log.info("Booking {} confirmed for branch {} on {} at {}",
                booking.getReference(), branch.getId(), booking.getAppointmentDate(), booking.getStartTime());
        events.publishEvent(new BookingConfirmedEvent(response));
        return response;
    }

    @Transactional(readOnly = true)
    public BookingResponse findBooking(String reference, String email) {
        return BookingResponse.from(findOwnedBooking(reference, email));
    }

    @Transactional
    public BookingResponse cancelBooking(String reference, String email) {
        Booking booking = findOwnedBooking(reference, email);
        TimeSlot slot = new TimeSlot(booking.getStartTime(), booking.getEndTime());
        if (bookingRules.hasStarted(booking.getAppointmentDate(), slot)) {
            throw new BusinessRuleException("Past appointments cannot be cancelled.");
        }
        booking.cancel(Instant.now(clock));
        // No explicit save needed: the entity is managed, so JPA writes the change on commit.

        BookingResponse response = BookingResponse.from(booking);
        log.info("Booking {} cancelled", booking.getReference());
        events.publishEvent(new BookingCancelledEvent(response));
        return response;
    }

    /** Same "not found" answer whether the reference is unknown or the email is wrong (no information leak). */
    private Booking findOwnedBooking(String reference, String email) {
        return bookingRepository.findByReference(reference.trim().toUpperCase(Locale.ROOT))
                .filter(b -> b.getCustomerEmail().equals(normaliseEmail(email)))
                .orElseThrow(() -> new NotFoundException(
                        "We could not find a booking with that reference and email address."));
    }

    private static boolean violates(DataIntegrityViolationException ex, String constraintName) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException cve
                    && constraintName.equalsIgnoreCase(cve.getConstraintName())) {
                return true;
            }
        }
        return false;
    }

    private static String normaliseEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
