package springsecurity.proposalmanagement.proposal.application;

import org.springframework.stereotype.Service;
import springsecurity.proposalmanagement.proposal.application.input.CreateProposalInput;
import springsecurity.proposalmanagement.proposal.application.output.ProposalOutput;
import springsecurity.proposalmanagement.proposal.domain.Owner;
import springsecurity.proposalmanagement.proposal.domain.ProposalRepository;

@Service
public class CreateProposalUseCase {

    private final ProposalRepository proposalRepository;

    public CreateProposalUseCase(ProposalRepository proposalRepository) {
        this.proposalRepository = proposalRepository;
    }

    public ProposalOutput execute(CreateProposalInput input, Owner owner) {
        var proposal = input.toDomain(owner);
        var save = proposalRepository.save(proposal);
        return ProposalOutput.from(save);
    }
}
