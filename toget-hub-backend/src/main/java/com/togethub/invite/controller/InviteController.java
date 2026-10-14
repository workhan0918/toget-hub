package com.togethub.invite.controller;

import com.togethub.invite.dto.request.InviteCreateRequest;
import com.togethub.invite.dto.response.InviteCreateResponse;
import com.togethub.invite.service.InviteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/invitations")
@RequiredArgsConstructor
public class InviteController {

    private final InviteService inviteService;

    @PostMapping
    public ResponseEntity<InviteCreateResponse> createInvitation(
            @PathVariable Long workspaceId,
            @Valid @RequestBody InviteCreateRequest request,
            Authentication authentication
    ) {
        InviteCreateResponse response = inviteService.createInvitation(
                workspaceId,
                authentication.getName(),
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
