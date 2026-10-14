package com.togethub.invite.dto.response;

import com.togethub.invite.domain.InviteStatus;

public record InviteAcceptResponse(
        Long workspaceId,
        String workspaceName,
        InviteStatus status
) {
}
