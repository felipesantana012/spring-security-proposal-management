package springsecurity.proposalmanagement.proposal.infrastructure.http.request;

import springsecurity.proposalmanagement.proposal.application.input.CreateProposalInput;

import java.util.Optional;

public record CreateProposalRequest (String title, Optional<String> description) {

    public CreateProposalInput toInput() {
        return new CreateProposalInput(title, description);
    }
}
