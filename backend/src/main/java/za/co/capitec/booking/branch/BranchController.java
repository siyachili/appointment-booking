package za.co.capitec.booking.branch;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    public List<BranchResponse> list() {
        return branchService.listBranches();
    }

    @GetMapping("/{id}")
    public BranchResponse get(@PathVariable Long id) {
        return BranchResponse.from(branchService.getBranch(id));
    }
}
