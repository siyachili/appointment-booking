package za.co.capitec.booking.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import za.co.capitec.booking.booking.BookingResponse;
import za.co.capitec.booking.config.AppProperties;
import za.co.capitec.booking.config.AppProperties.EmailMode;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Builds and sends customer emails. Depending on {@code app.notifications.email-mode} the email is either
 * written to the log (LOG) or sent over SMTP (SMTP). With docker compose, SMTP goes to Mailpit,
 * a fake mail server with a web inbox at http://localhost:8025, so the "sending" is simulated end to end.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    private final JavaMailSender mailSender;
    private final AppProperties.Notifications settings;

    public EmailService(JavaMailSender mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.settings = properties.notifications();
    }

    public void sendBookingConfirmation(BookingResponse booking) {
        String body = """
                Hi %s,

                Your appointment is confirmed.

                Reference: %s
                Branch:    %s, %s, %s
                Date:      %s
                Time:      %s - %s

                Please bring your ID document. If you can no longer make it, you can cancel
                online using your reference number and this email address.
                """.formatted(booking.customerName(), booking.reference(),
                booking.branch().name(), booking.branch().address(), booking.branch().city(),
                DATE_FORMAT.format(booking.date()), booking.startTime(), booking.endTime());
        send(booking.customerEmail(), "Appointment confirmed - " + booking.reference(), body);
    }

    public void sendCancellationNotice(BookingResponse booking) {
        String body = """
                Hi %s,

                Your appointment %s at %s on %s at %s has been cancelled.
                """.formatted(booking.customerName(), booking.reference(), booking.branch().name(),
                DATE_FORMAT.format(booking.date()), booking.startTime());
        send(booking.customerEmail(), "Appointment cancelled - " + booking.reference(), body);
    }

    private void send(String to, String subject, String body) {
        if (settings.emailMode() == EmailMode.LOG) {
            log.info("Simulated email (EMAIL_MODE=LOG)\nTo: {}\nSubject: {}\n\n{}", to, subject, body);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.fromAddress());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
            log.info("Email '{}' sent", subject);
        } catch (MailException ex) {
            // The booking itself is already saved; a failed email must not undo it. In a real system this
            // would go to a retry queue (e.g. a transactional outbox) instead of only being logged.
            log.warn("Could not send email '{}': {}", subject, ex.getMessage());
        }
    }
}
