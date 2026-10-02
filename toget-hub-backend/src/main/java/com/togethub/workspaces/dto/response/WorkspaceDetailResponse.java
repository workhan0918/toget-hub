package com.togethub.workspaces.dto.response;

import java.util.List;

// 이름, 설명, 멤버 목록 조회를 한 번에 응답
public record WorkspaceDetailResponse(
        WorkspaceResponse workspace,
        List<WorkspaceMemberResponse> members
) {
}
