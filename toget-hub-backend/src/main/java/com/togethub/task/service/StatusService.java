package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.dto.response.StatusResponse;
import com.togethub.task.repository.StatusRepository;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatusService {

    private final StatusRepository statusRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    public List<StatusResponse> getStatuses(
            Long projectId,
            String requesterEmail
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "프로젝트를 찾을 수 없습니다."
                ));

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "유저를 찾을 수 없습니다."
                ));

        boolean isProjectMember =
                projectMemberRepository.existsByProjectIdAndUserId(
                        projectId,
                        requester.getId()
                );

        boolean isWorkspaceMember =
                workspaceMemberRepository.existsByWorkspacesIdAndUserId(
                        project.getWorkspace().getId(),
                        requester.getId()
                );

        if (!isProjectMember && !isWorkspaceMember) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "프로젝트를 열람할 권한이 없습니다."
            );
        }

        return statusRepository.findByProjectIdOrderByPosition(projectId)
                .stream()
                .map(StatusResponse::from)
                .toList();
    }
}
