package springsecurity.proposalmanagement.proposal.application.list;

import springsecurity.proposalmanagement.proposal.domain.OwnerId;
import springsecurity.proposalmanagement.proposal.domain.Proposal;

import java.util.List;

public interface Strategy {

    List<Proposal>getProposals(OwnerId ownerId);
    AccessScope getScope();
}
