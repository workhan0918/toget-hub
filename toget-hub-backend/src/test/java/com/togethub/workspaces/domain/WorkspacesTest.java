package com.togethub.workspaces.domain;

import com.togethub.auth.domain.User;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class WorkspacesTest {

    @Test
    @DisplayName("워크스페이스 이름과 설명을 수정한다.")
    void updateByOwner() {
        // given
        User owner = new User(
                "owner@test.com",
                "encoded-password",
                "소유자",
                "owner",
                "010-1234-5678"
        );

        Workspaces workspace = new Workspaces(
                "수정 전 이름",
                "수정 전 설명",
                owner
        );

        // when
        workspace.update("수정 후 이름", "수정 후 설명");

        // then
        assertEquals("수정 후 이름", workspace.getName());
        assertEquals("수정 후 설명", workspace.getDescription());
    }

}