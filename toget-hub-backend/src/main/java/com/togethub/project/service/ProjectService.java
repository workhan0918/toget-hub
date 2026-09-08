package com.togethub.project.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.dto.request.ProjectCreateRequest;
import com.togethub.project.dto.request.ProjectUpdateRequest;
import com.togethub.project.dto.response.ProjectResponse;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Status;
import com.togethub.task.domain.Task;
import com.togethub.task.repository.StatusRepository;
import com.togethub.task.repository.TaskRepository;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final StatusRepository statusRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    // 프로젝트 생성시 자동으로 만들어지는 기본 상태 3종
    private static final String[][] DEFAULT_STATUSES = {
            {"해야할 일", "#94A3B8"},
            {"진행중", "#3B82F6"},
            {"완료", "#22C55E"}
    };

    // PROJ-01 프로젝트 생성
    @Transactional
    public ProjectResponse create(Long workspaceId, String requesterEmail, ProjectCreateRequest request) {
        Workspaces workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow( () -> new CustomException(HttpStatus.NOT_FOUND, "워크스페이스를 찾을 수 없습니다."));

        User requester = getUserByEmail(requesterEmail);

        // 워크스페이스를 만든 사람만 프로젝트 생성 가능
        if (!workspace.getOwner().getEmail().equals(requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "워크스페이스 소유자만 프로젝트를 생성 할 수 있습니다.");
        }

        Project project = new Project(workspace, request.name(), request.description(), requester);
        Project saved = projectRepository.save(project);

        projectMemberRepository.save(new ProjectMember(saved, requester, MemberRole.OWNER));

        for (int position = 0; position < DEFAULT_STATUSES.length; position ++) {
            String[] defaultStatus = DEFAULT_STATUSES[position];

            statusRepository.save(
                    new Status(
                            saved,
                            defaultStatus[0],
                            defaultStatus[1],
                            true,
                            position
                    )
            );
        }

        return ProjectResponse.from(saved);
    }

    public List<ProjectResponse> getByWorkspace(Long workspaceId) {
        return projectRepository.findByWorkspaceId(workspaceId)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse getDetail(Long projectId) {
        return ProjectResponse.from(getProject(projectId));
    }

    @Transactional
    public ProjectResponse update(Long projectId, String requesterEmail, ProjectUpdateRequest request) {
        Project project = getProject(projectId);
        requireOwner(project, requesterEmail);

        project.rename(request.name());
        return ProjectResponse.from(project);
    }

    @Transactional
    public void delete(Long projectId, String requesterEmail) {
        Project project = getProject(projectId);
        requireOwner(project, requesterEmail);
        // 태스크는 프로젝트와 함께 연쇄 삭제.
        // FK제약 때문에 순서 중요 : 댓글 -> 태스크 -> 상태 -> 프로젝트 멤버 -> 프로젝트 순으로 삭제
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        for (Task task : tasks) {
            // comment 기능 구현 후 가능
//            commentRepository.deleteAll(commentRepository.findByTaskId(task.getId()));
        }
        taskRepository.deleteAll(tasks);

        statusRepository.deleteAll(statusRepository.findByProjectIdOrderByPosition(projectId));
        projectMemberRepository.deleteAll(projectMemberRepository.findByProjectId(projectId));
        projectRepository.delete(project);
    }

    private void requireOwner(Project project, String requesterEmail) {

    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다."));
    }

    private User getUserByEmail(String requesterEmail) {
        return userRepository.findByEmail(requesterEmail).orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."));
    }
}
