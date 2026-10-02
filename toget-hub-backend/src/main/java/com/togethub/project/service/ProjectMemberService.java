package com.togethub.project.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.dto.request.ProjectMemberAddRequest;
import com.togethub.project.dto.response.ProjectMemberResponse;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    // PROJ-06 멤버추가
    @Transactional
    public ProjectMemberResponse addMember(
            Long projectId,
            String requesterEmail,
            ProjectMemberAddRequest request
    ) {
        Project project = getProject(projectId);

        requireOwner(project, requesterEmail);

        User targetUser = getUserById(request.userId());

        Workspaces workspace = project.getWorkspace();

        if (!workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspace.getId(), targetUser.getId())) {
            throw new CustomException(
                    HttpStatus.BAD_REQUEST,
                    "해당 유저가 워크스페이스 멤버가 아닙니다."
            );
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, targetUser.getId())) {
            throw new CustomException(
                    HttpStatus.CONFLICT,
                    "해당 유저가 이미 프로젝트 멤버입니다."
            );
        }

        ProjectMember projectMember = new ProjectMember(
                project,
                targetUser,
                MemberRole.MEMBER
        );

        ProjectMember save = projectMemberRepository.save(projectMember);

        return ProjectMemberResponse.from(save);
    }

    // PROJ-07 멤버 조회
    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getMembers(
            Long projectId,
            String requesterEmail
    ) {
        Project project = getProject(projectId);
        User requester = getUserByEmail(requesterEmail);

        if (!workspaceMemberRepository
                .existsByWorkspacesIdAndUserId(
                        project.getWorkspace()
                                .getId()
                        , requester.getId()
                )
        ) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "워크스페이스 멤버만 조회할 수 있습니다."
            );
        }

        return projectMemberRepository.findByProjectIdWithUser(projectId)
                .stream()
                .map(ProjectMemberResponse::from)
                .toList();
    }

    // PROJ-08 멤버 추방
    @Transactional
    public void removeMember(
            Long projectId,
            String requesterEmail,
            Long targetUserId
    ) {
        Project project = getProject(projectId);
        User targetUser = getUserById(targetUserId);

        requireOwner(project, requesterEmail);
        if (requesterEmail.equals(targetUser.getEmail())) {
            throw new CustomException(
                    HttpStatus.CONFLICT,
                    "본인은 추방 할 수 없습니다."
            );
        }

        ProjectMember targetMember =
                projectMemberRepository
                        .findByProjectIdAndUserId(
                                projectId,
                                targetUser.getId()
                        )
                        .orElseThrow(() -> new CustomException(
                                HttpStatus.NOT_FOUND,
                                "프로젝트에 속해있지 않은 유저입니다."
                        ));

        projectMemberRepository.delete(targetMember);
    }

    private User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "유저를 찾을 수 없습니다."
                ));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "프로젝트를 찾을 수 없습니다."
                ));
    }

    private User getUserByEmail(String requesterEmail) {
        return userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "유저를 찾을 수 없습니다."
                ));
    }

    // 프로젝트 소유자 검증
    private void requireOwner(Project project, String requesterEmail) {
        User requester = getUserByEmail(requesterEmail);

        if (!project.getOwner().getId().equals(requester.getId())) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "프로젝트 소유자만 할 수 있는 작업입니다."
            );
        }
    }
}
