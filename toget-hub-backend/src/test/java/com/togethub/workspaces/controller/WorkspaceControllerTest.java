package com.togethub.workspaces.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceMemberResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
import com.togethub.workspaces.service.WorkspaceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkspaceController.class)
@Import(SecurityConfig.class)
class WorkspaceControllerTest {

    private static final String OWNER_EMAIL = "owner@test.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WorkspaceService workspaceService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("W-01 워크스페이스를 생성하면 201과 생성 결과를 반환한다")
    void create() throws Exception {
        WorkspaceCreateRequest request =
                new WorkspaceCreateRequest("취업 준비", "일본 취업 준비용 워크스페이스");
        WorkspaceResponse response = new WorkspaceResponse(
                1L,
                "취업 준비",
                "일본 취업 준비용 워크스페이스",
                10L,
                "소유자",
                LocalDateTime.of(2026, 9, 10, 12, 0),
                LocalDateTime.of(2026, 9, 10, 12, 0)
        );

        when(workspaceService.create(OWNER_EMAIL, request)).thenReturn(response);

        mockMvc.perform(post("/api/v1/workspaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("취업 준비"))
                .andExpect(jsonPath("$.ownerId").value(10L))
                .andExpect(jsonPath("$.ownerName").value("소유자"));

        verify(workspaceService).create(OWNER_EMAIL, request);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("W-02 인증 사용자의 워크스페이스 목록을 반환한다")
    void getMyWorkspaces() throws Exception {
        WorkspaceResponse response = new WorkspaceResponse(
                1L,
                "취업 준비",
                "설명",
                10L,
                "소유자",
                LocalDateTime.of(2026, 9, 10, 12, 0),
                LocalDateTime.of(2026, 9, 10, 12, 0)
        );

        when(workspaceService.getMyWorkspaces(OWNER_EMAIL))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/workspaces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("취업 준비"));

        verify(workspaceService).getMyWorkspaces(OWNER_EMAIL);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("W-03 워크스페이스 상세와 멤버 목록을 반환한다")
    void getDetail() throws Exception {
        Long workspaceId = 1L;
        LocalDateTime joinedAt = LocalDateTime.of(2026, 9, 10, 12, 0);
        WorkspaceResponse workspace = new WorkspaceResponse(
                workspaceId,
                "취업 준비",
                "설명",
                10L,
                "소유자",
                joinedAt,
                joinedAt
        );
        WorkspaceMemberResponse member = new WorkspaceMemberResponse(
                20L,
                "팀원",
                "member@test.com",
                "MEMBER",
                joinedAt
        );
        WorkspaceDetailResponse response =
                new WorkspaceDetailResponse(workspace, List.of(member));

        when(workspaceService.getDetail(workspaceId, OWNER_EMAIL))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/workspaces/{workspaceId}", workspaceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspace.id").value(workspaceId))
                .andExpect(jsonPath("$.workspace.name").value("취업 준비"))
                .andExpect(jsonPath("$.members[0].userId").value(20L))
                .andExpect(jsonPath("$.members[0].role").value("MEMBER"));

        verify(workspaceService).getDetail(workspaceId, OWNER_EMAIL);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("W-04 워크스페이스를 수정하면 200과 수정 결과를 반환한다")
    void update() throws Exception {
        Long workspaceId = 1L;
        WorkSpaceUpdateRequest request =
                new WorkSpaceUpdateRequest("수정된 이름", "수정된 설명");
        WorkspaceUpdateResponse response =
                new WorkspaceUpdateResponse(workspaceId, "수정된 이름", "수정된 설명");

        when(workspaceService.update(workspaceId, OWNER_EMAIL, request))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/workspaces/{workspaceId}", workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(workspaceId))
                .andExpect(jsonPath("$.name").value("수정된 이름"))
                .andExpect(jsonPath("$.description").value("수정된 설명"));

        verify(workspaceService).update(workspaceId, OWNER_EMAIL, request);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("W-05 워크스페이스를 삭제하면 204를 반환한다")
    void deleteWorkspace() throws Exception {
        Long workspaceId = 1L;

        mockMvc.perform(delete("/api/v1/workspaces/{workspaceId}", workspaceId))
                .andExpect(status().isNoContent());

        verify(workspaceService).delete(workspaceId, OWNER_EMAIL);
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 워크스페이스 API를 호출할 수 없다")
    void getMyWorkspaces_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(workspaceService);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("INV-03 워크스페이스 멤버를 추방하면 204 반환")
    void removeMember() throws Exception {
        // given
        Long workspaceId = 1L;
        Long targetUserId = 20L;

        // when & then
        mockMvc.perform(delete("/api/v1/workspaces/{workspaceId}/members/{userId}",
                        workspaceId,
                        targetUserId
                ))
                .andExpect(status().isNoContent());

        verify(workspaceService).removeMember(
                workspaceId,
                targetUserId,
                OWNER_EMAIL
        );
    }
}
