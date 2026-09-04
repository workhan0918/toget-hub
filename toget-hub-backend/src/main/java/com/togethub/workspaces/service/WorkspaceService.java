package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.Workspace;
import com.togethub.workspaces.domain.WorkspaceMember;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    // CREATE
    @Transactional
    public WorkspaceResponse create(String requesterEmail, WorkspaceCreateRequest request) {
        User owner = getUserByEmail(requesterEmail);

        Workspace workspace = new Workspace(request.name(), request.description(), owner);
        Workspace saved = workspaceRepository.save(workspace);

        // 워크 스페이스를 만든 사람도 workspace_members에 OWNER로 같이 등록
        // owner_id 컬럼이랑 workspace_members 둘 다에 owner 정보가 들어가는 구조
        workspaceMemberRepository.save(new WorkspaceMember(saved, owner, MemberRole.OWNER));

        return WorkspaceResponse.from(saved);
    }

    // UPDATE 수정
    @Transactional
    public WorkspaceResponse update(Long workspaceId, String requesterEmail, WorkSpaceUpdateRequest request) {
        Workspace workspace = getWorkspace(workspaceId);
        requireOwner(workspace, requesterEmail);

        workspace.update(request.name(), request.description());
        return WorkspaceResponse.from(workspace);
    }

    @Transactional
    public void delete(Long workSpaceId, String requesterEmail) {
        Workspace workspace = getWorkspace(workSpaceId);
        requireOwner(workspace, requesterEmail);

        // 하위 프로젝트가 1개 이상이면 삭제 불가
        long projectCount = projectRepository.countByWorkSpaceId(workSpaceId);
        if (projectCount > 0) {
            throw new CustomException(HttpStatus.CONFLICT, "하위 프로젝트가 존재해 워크스페이스를 삭제할 수 없습니다.");
        }

        workspaceMemberRepository.deleteAll(workspaceMemberRepository.findByWorkspaceId(workSpaceId));
        workspaceRepository.delete(workspace);
    }

    // 권한 확인 메소드
    private void requireOwner(Workspace workspace, String requesterEmail) {
        if (!workspace.getOwner().getEmail().equals(requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "관리자만 할 수 있는 작업입니다.");
        }
    }

    private Workspace getWorkspace(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "워크스페이스를 찾을 수 없습니다."));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "사용자를 찾을 수 없습니다."));
    }
}
