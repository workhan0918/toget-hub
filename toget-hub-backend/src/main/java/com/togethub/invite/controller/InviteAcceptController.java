package com.togethub.invite.controller;

import com.togethub.invite.dto.response.InviteAcceptResponse;
import com.togethub.invite.service.InviteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
public class InviteAcceptController {

    private final InviteService inviteService;

    @PostMapping("/{token}/accept")
    public ResponseEntity<InviteAcceptResponse> acceptInvitation(
            @PathVariable String token,
            Authentication authentication
    ) {
        InviteAcceptResponse response =
                inviteService.acceptInvitation(
                        token,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

}
