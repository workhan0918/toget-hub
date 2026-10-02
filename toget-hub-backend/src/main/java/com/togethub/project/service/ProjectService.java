package com.togethub.project.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.repository.LabelRepository;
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
    private final CommentRepository commentRepository;
    private final LabelRepository labelRepository;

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

    // PROJ-02 프로젝트 수정
    @Transactional
    public ProjectResponse update(Long projectId, String requesterEmail, ProjectUpdateRequest request) {
        Project project = getProject(projectId);
        requireOwner(project, requesterEmail);

        project.update(request.name(), request.description());

        return ProjectResponse.from(project);
    }

    // PROJ-03 프로젝트 목록 조회
    @Transactional(readOnly = true)
    public List<ProjectResponse> getByWorkspace(
            Long workspaceId,
            String requesterEmail) {

        User requester = getUserByEmail(requesterEmail);
        Workspaces workspace = getWorkspace(workspaceId);

        if (!workspaceMemberRepository.existsByWorkspacesIdAndUserId(
                workspaceId,
                requester.getId()
        )) {
            throw  new CustomException(
                    HttpStatus.FORBIDDEN,
                    "워크스페이스 멤버만 프로젝트 목록을 조회할 수 있습니다."
            );
        }

        return projectRepository.findByWorkspaceId(workspace.getId())
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    // PROJ-04 프로젝트 상세 조회
    @Transactional(readOnly = true)
    public ProjectResponse getDetail(
            Long projectId,
            String requesterEmail
    ) {
        Project project = getProject(projectId);
        User requester = getUserByEmail(requesterEmail);

        if (!projectMemberRepository.existsByProjectIdAndUserId(
                projectId,
                requester.getId()
        )) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "프로젝트 멤버만 조회할 수 있습니다."
            );
        }

        return ProjectResponse.from(project);
    }

    // PROJ-05 프로젝트 삭제
    @Transactional
    public void delete(Long projectId, String requesterEmail) {
        Project project = getProject(projectId);
        requireOwner(project, requesterEmail);
        // 태스크는 프로젝트와 함께 연쇄 삭제.
        // FK 제약 때문에 댓글 -> 태스크(연결된 task_labels 포함) -> 라벨 -> 상태 -> 멤버 -> 프로젝트 순으로 삭제
        commentRepository.deleteAllByProjectId(projectId);
        List<Task> tasks = taskRepository.findByProjectId(projectId);
        taskRepository.deleteAll(tasks);
        taskRepository.flush();

        List<Label> labels = labelRepository.findByProjectIdOrderByIdAsc(projectId);
        labelRepository.deleteAll(labels);
        labelRepository.flush();

        statusRepository.deleteAll(
                statusRepository.findByProjectIdOrderByPosition(projectId)
        );

        projectMemberRepository.deleteAll(
                projectMemberRepository.findByProjectId(projectId)
        );

        projectRepository.delete(project);
    }

    // 프로젝트 소유자 검증
    private void requireOwner(Project project, String requesterEmail) {
        User requester = getUserByEmail(requesterEmail);

        if(!project.getOwner().getId().equals(requester.getId())) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "프로젝트 소유자만 할 수 있는 작업입니다."
            );
        }
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "프로젝트를 찾을 수 없습니다."
                ));
    }

    private Workspaces getWorkspace(Long workspaceId) {
        return workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "워크스페이스를 찾을 수 없습니다."
                ));
    }

    private User getUserByEmail(String requesterEmail) {
        return userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "유저를 찾을 수 없습니다."
                ));
    }
}
