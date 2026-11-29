package za.co.capitec.booking.branch;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "branch")
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Column(name = "slot_duration_minutes", nullable = false)
    private int slotDurationMinutes;

    @OneToMany(mappedBy = "branch", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("dayOfWeek")
    private List<OpeningHours> openingHours = new ArrayList<>();

    protected Branch() {
        // for JPA
    }

    public Branch(String code, String name, String address, String city, int slotDurationMinutes) {
        this.code = code;
        this.name = name;
        this.address = address;
        this.city = city;
        this.slotDurationMinutes = slotDurationMinutes;
    }

    public void addOpeningHours(OpeningHours hours) {
        hours.setBranch(this);
        openingHours.add(hours);
    }

    public void updateDetails(String code, String name, String address, String city, int slotDurationMinutes) {
        this.code = code;
        this.name = name;
        this.address = address;
        this.city = city;
        this.slotDurationMinutes = slotDurationMinutes;
    }

    /**
     * Makes the weekly hours exactly {@code newHours} (one entry per open day; a missing day means closed).
     * <p>
     * Existing rows are updated in place rather than "delete all, insert all". On flush Hibernate runs INSERTs
     * before DELETEs, so re-inserting a day that is still in the table would break the one-row-per-day
     * unique constraint.
     */
    public void replaceOpeningHours(List<OpeningHours> newHours) {
        openingHours.removeIf(existing ->
                newHours.stream().noneMatch(h -> h.getDayOfWeek() == existing.getDayOfWeek()));
        for (OpeningHours hours : newHours) {
            openingHoursOn(hours.getDayOfWeek()).ifPresentOrElse(
                    existing -> existing.changeTimes(hours.getOpenTime(), hours.getCloseTime()),
                    () -> addOpeningHours(hours));
        }
    }

    /** Trading hours for the given weekday, or empty if the branch is closed that day. */
    public Optional<OpeningHours> openingHoursOn(DayOfWeek day) {
        return openingHours.stream().filter(h -> h.getDayOfWeek() == day).findFirst();
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public List<OpeningHours> getOpeningHours() {
        return openingHours;
    }
}
