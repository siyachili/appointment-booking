package za.co.capitec.booking.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import za.co.capitec.booking.branch.Branch;
import za.co.capitec.booking.common.BusinessRuleException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Short, human-friendly code the customer uses to find or cancel the booking. */
    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", updatable = false)
    private Branch branch;

    @Column(name = "appointment_date", nullable = false, updatable = false)
    private LocalDate appointmentDate;

    @Column(name = "start_time", nullable = false, updatable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false, updatable = false)
    private LocalTime endTime;

    @Column(name = "customer_name", nullable = false)
    private String customerName;

    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    /** Optimistic locking: two concurrent updates of the same booking cannot silently overwrite each other. */
    @Version
    private long version;

    protected Booking() {
        // for JPA
    }

    private Booking(String reference, Branch branch, LocalDate appointmentDate, LocalTime startTime,
                    LocalTime endTime, String customerName, String customerEmail, String customerPhone,
                    String reason, Instant createdAt) {
        this.reference = reference;
        this.branch = branch;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
        this.reason = reason;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = createdAt;
    }

    public static Booking confirmed(String reference, Branch branch, LocalDate date, TimeSlot slot,
                                    String customerName, String customerEmail, String customerPhone,
                                    String reason, Instant createdAt) {
        return new Booking(reference, branch, date, slot.start(), slot.end(), customerName, customerEmail,
                customerPhone, reason, createdAt);
    }

    public void cancel(Instant now) {
        if (status == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("This booking has already been cancelled.");
        }
        this.status = BookingStatus.CANCELLED;
        this.cancelledAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Branch getBranch() {
        return branch;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getReason() {
        return reason;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
