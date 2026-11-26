package za.co.capitec.booking.branch;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.capitec.booking.common.NotFoundException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public List<BranchResponse> listBranches() {
        return branchRepository.findAllByOrderByNameAsc().stream().map(BranchResponse::from).toList();
    }

    public Branch getBranch(Long id) {
        return branchRepository.findWithOpeningHoursById(id)
                .orElseThrow(() -> new NotFoundException("Branch %d not found.".formatted(id)));
    }
}
