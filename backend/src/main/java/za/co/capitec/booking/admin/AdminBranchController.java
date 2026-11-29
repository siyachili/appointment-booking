package za.co.capitec.booking.admin;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import za.co.capitec.booking.booking.BookingResponse;
import za.co.capitec.booking.branch.BranchResponse;
import za.co.capitec.booking.branch.BranchService;

import java.time.LocalDate;
import java.util.List;

/**
 * Staff endpoints. Every path under /api/admin needs the staff login (see SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin/branches")
public class AdminBranchController {

    private final AdminBranchService adminBranchService;
    private final BranchService branchService;

    public AdminBranchController(AdminBranchService adminBranchService, BranchService branchService) {
        this.adminBranchService = adminBranchService;
        this.branchService = branchService;
    }

    /** Same list as the public endpoint; the admin page also uses it to check the login. */
    @GetMapping
    public List<BranchResponse> list() {
        return branchService.listBranches();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse create(@Valid @RequestBody BranchRequest request) {
        return adminBranchService.createBranch(request);
    }

    @PutMapping("/{id}")
    public BranchResponse update(@PathVariable Long id, @Valid @RequestBody BranchRequest request) {
        return adminBranchService.updateBranch(id, request);
    }

    @GetMapping("/{id}/bookings")
    public List<BookingResponse> bookings(@PathVariable Long id,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return adminBranchService.bookingsOn(id, date);
    }
}
