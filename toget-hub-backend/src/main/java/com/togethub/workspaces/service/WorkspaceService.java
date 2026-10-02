package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.invite.repository.WorkspaceInviteRepository;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.WorkspaceMember;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceMemberResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceInviteRepository workspaceInviteRepository;

    // WORK-01
    @Transactional
    public WorkspaceResponse create(String requesterEmail, WorkspaceCreateRequest request) {
        User owner = getUserByEmail(requesterEmail);

        Workspaces workspaces = new Workspaces(request.name(), request.description(), owner);
        Workspaces saved = workspaceRepository.save(workspaces);

        // 워크 스페이스를 만든 사람도 workspace_members에 OWNER로 같이 등록
        // owner_id 컬럼이랑 workspace_members 둘 다에 owner 정보가 들어가는 구조
        workspaceMemberRepository.save(new WorkspaceMember(saved, owner, MemberRole.OWNER));

        return WorkspaceResponse.from(saved);
    }

    // WORK-02 - 로그인 사용자가 속한 워크스페이스 목록 조회
    @Transactional(readOnly = true)
    public List<WorkspaceResponse> getMyWorkspaces(String requesterEmail) {
        User requester = getUserByEmail(requesterEmail);

        return workspaceMemberRepository.findAllWithWorkspaceByUserId(requester.getId())
                .stream()
                .map(WorkspaceMember::getWorkspaces)
                .map(WorkspaceResponse::from)
                .toList();
    }

    // WORK-03 - 워크스페이스 기본 정보와 멤버 목록 조회
    @Transactional(readOnly = true)
    public WorkspaceDetailResponse getDetail(Long workspaceId, String requesterEmail) {
        Workspaces workspaces = getWorkspace(workspaceId);
        User requester = getUserByEmail(requesterEmail);
        requireMember(workspaceId, requester.getId());

        List<WorkspaceMemberResponse> members = workspaceMemberRepository
                .findAllWithUserByWorkspaceId(workspaceId)
                .stream()
                .map(WorkspaceMemberResponse::from)
                .toList();

        return new WorkspaceDetailResponse(WorkspaceResponse.from(workspaces), members);
    }

    // WORK-04 수정
    @Transactional
    public WorkspaceUpdateResponse update(Long workspaceId, String requesterEmail, WorkSpaceUpdateRequest request) {
        Workspaces workspaces = getWorkspace(workspaceId);
        requireOwner(workspaces, requesterEmail);

        workspaces.update(request.name(), request.description());
        return WorkspaceUpdateResponse.from(workspaces);
    }

    // WORK-05 삭제
    @Transactional
    public void delete(Long workSpaceId, String requesterEmail) {
        Workspaces workspaces = getWorkspace(workSpaceId);
        requireOwner(workspaces, requesterEmail);

        // 하위 프로젝트가 1개 이상이면 삭제 불가
        long projectCount = projectRepository.countByWorkspaceId(workSpaceId);
        if (projectCount > 0) {
            throw new CustomException(HttpStatus.CONFLICT, "하위 프로젝트가 존재해 워크스페이스를 삭제할 수 없습니다.");
        }

        workspaceInviteRepository.deleteByWorkspaceId(workSpaceId);
        workspaceMemberRepository.deleteAll(workspaceMemberRepository.findByWorkspacesId(workSpaceId));
        workspaceRepository.delete(workspaces);
    }

    private void requireMember(Long workspaceId, Long userId) {
        if (!workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspaceId, userId)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "워크스페이스 멤버만 조회할 수 있습니다.");
        }
    }

    // WM-02 멤버 추방
    @Transactional
    public void removeMember(
            Long workspaceId,
            Long targetUserId,
            String requesterEmail) {

        Workspaces workspaces = getWorkspace(workspaceId);
        requireOwner(workspaces, requesterEmail);

        WorkspaceMember targetMember = workspaceMemberRepository
                .findByWorkspacesIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "워크스페이스 멤버를 찾을 수 없습니다."
                ));

        if (workspaces.getOwner().getId().equals(targetUserId)) {
            throw new CustomException(
                    HttpStatus.CONFLICT,
                    "워크스페이스 소유자는 추방할 수 없습니다."
            );
        }

        projectMemberRepository.deleteAll(
                projectMemberRepository.findAllByProjectWorkspaceIdAndUserId(
                        workspaceId,
                        targetUserId
                )
        );

        workspaceMemberRepository.delete(targetMember);
    }

    // 권한 확인 메소드
    private void requireOwner(Workspaces workspaces, String requesterEmail) {
        if (!workspaces.getOwner().getEmail().equals(requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "관리자만 할 수 있는 작업입니다.");
        }
    }

    private Workspaces getWorkspace(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "워크스페이스를 찾을 수 없습니다."));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "사용자를 찾을 수 없습니다."));
    }
}
