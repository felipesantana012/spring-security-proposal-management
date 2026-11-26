package springsecurity.proposalmanagement.proposal.domain;

import java.util.UUID;

public record OwnerId(UUID id) {

    public OwnerId() {
        this(UUID.randomUUID());
    }
}
