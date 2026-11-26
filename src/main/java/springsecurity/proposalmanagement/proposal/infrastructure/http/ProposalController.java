package springsecurity.proposalmanagement.proposal.infrastructure.http;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import springsecurity.proposalmanagement.auth.domain.UserRole;
import springsecurity.proposalmanagement.auth.infrastructure.persistence.entity.User;
import springsecurity.proposalmanagement.proposal.application.CreateProposalUseCase;
import springsecurity.proposalmanagement.proposal.application.ListProposalUseCase;
import springsecurity.proposalmanagement.proposal.application.list.AccessScope;
import springsecurity.proposalmanagement.proposal.domain.Owner;
import springsecurity.proposalmanagement.proposal.domain.OwnerId;
import springsecurity.proposalmanagement.proposal.infrastructure.http.request.CreateProposalRequest;
import springsecurity.proposalmanagement.proposal.infrastructure.http.response.ProposalResponse;

import java.util.List;

@RestController
@RequestMapping("/proposals")
public class ProposalController {

    private final CreateProposalUseCase createProposalUseCase;
    private final ListProposalUseCase listProposalUseCase;

    public ProposalController(CreateProposalUseCase createProposalUseCase, ListProposalUseCase listProposalUseCase) {
        this.createProposalUseCase = createProposalUseCase;
        this.listProposalUseCase = listProposalUseCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('INFLUENCER')")
    public ProposalResponse createProposal(@RequestBody CreateProposalRequest request, @AuthenticationPrincipal User user) {
        var owner = new Owner(new OwnerId(user.getId()), user.getUsername());
        var output = this.createProposalUseCase.execute(request.toInput(), owner);
        return ProposalResponse.from(output);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INFLUENCER', 'BRAND')")
    public List<ProposalResponse> findAllProposals(@AuthenticationPrincipal User user) {
        var accessScope = getAccessScope(user.getRole());
        var ownerId = new OwnerId(user.getId());
        return listProposalUseCase.execute(accessScope, ownerId)
                .stream()
                .map(ProposalResponse::from)
                .toList();
    }

    private static AccessScope getAccessScope(UserRole role) {
        return switch (role){
            case ROLE_INFLUENCER -> AccessScope.OWN;
            case ROLE_BRAND -> AccessScope.ALL;
        };
    }
}
