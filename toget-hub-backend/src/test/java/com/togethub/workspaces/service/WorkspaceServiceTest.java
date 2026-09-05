package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WorkspaceService workspaceService;

    @Test
    @DisplayName("워크스페이스 OWNER는 이름과 설명을 수정할 수 있다")
    void updateByOwner() {
        // given
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        WorkSpaceUpdateRequest request =
                new WorkSpaceUpdateRequest("수정 후 이름", "수정 후 설명");

        when(workspaceRepository.findById(10L))
                .thenReturn(Optional.of(workspace));

        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn("owner@test.com");

        when(workspace.getId()).thenReturn(10L);
        when(workspace.getName()).thenReturn("수정 후 이름");
        when(workspace.getDescription()).thenReturn("수정 후 설명");

        // when
        WorkspaceUpdateResponse result =
                workspaceService.update(10L, "owner@test.com", request);

        // then
        verify(workspace).update("수정 후 이름", "수정 후 설명");

        assertEquals(10L, result.id());
        assertEquals("수정 후 이름", result.name());
        assertEquals("수정 후 설명", result.description());
    }
}
