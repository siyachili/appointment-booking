package za.co.capitec.booking.booking;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Start times that are already taken (confirmed) at a branch on a day. */
    @Query("""
            select b.startTime from Booking b
            where b.branch.id = :branchId
              and b.appointmentDate = :date
              and b.status = za.co.capitec.booking.booking.BookingStatus.CONFIRMED
            """)
    Set<LocalTime> findBookedStartTimes(@Param("branchId") Long branchId, @Param("date") LocalDate date);

    @EntityGraph(attributePaths = "branch")
    Optional<Booking> findByReference(String reference);

    /** All bookings (confirmed and cancelled) at a branch on a day, for the staff view. */
    @EntityGraph(attributePaths = "branch")
    List<Booking> findByBranchIdAndAppointmentDateOrderByStartTimeAsc(Long branchId, LocalDate date);

    /** Confirmed bookings at a branch from a date onwards, earliest first. */
    @Query("""
            select b from Booking b
            where b.branch.id = :branchId
              and b.appointmentDate >= :fromDate
              and b.status = za.co.capitec.booking.booking.BookingStatus.CONFIRMED
            order by b.appointmentDate, b.startTime
            """)
    List<Booking> findConfirmedFrom(@Param("branchId") Long branchId, @Param("fromDate") LocalDate fromDate);
}
