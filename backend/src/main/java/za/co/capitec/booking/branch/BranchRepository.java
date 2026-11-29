package za.co.capitec.booking.branch;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    /** Loads branches together with their opening hours in one query (avoids N+1 selects). */
    @EntityGraph(attributePaths = "openingHours")
    List<Branch> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "openingHours")
    Optional<Branch> findWithOpeningHoursById(Long id);

    Optional<Branch> findByCode(String code);
}
