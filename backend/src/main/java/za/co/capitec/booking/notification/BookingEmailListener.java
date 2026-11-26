package za.co.capitec.booking.notification;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import za.co.capitec.booking.booking.BookingCancelledEvent;
import za.co.capitec.booking.booking.BookingConfirmedEvent;

/**
 * Sends emails in reaction to booking events.
 * <ul>
 *   <li>{@code AFTER_COMMIT}: only email once the booking is really saved. If the transaction rolls back
 *       (e.g. the slot was taken), no email goes out.</li>
 *   <li>{@code @Async}: the customer gets their HTTP response immediately; a slow or broken mail server
 *       cannot fail or delay the booking.</li>
 * </ul>
 */
@Component
public class BookingEmailListener {

    private final EmailService emailService;

    public BookingEmailListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingConfirmed(BookingConfirmedEvent event) {
        emailService.sendBookingConfirmation(event.booking());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingCancelled(BookingCancelledEvent event) {
        emailService.sendCancellationNotice(event.booking());
    }
}
