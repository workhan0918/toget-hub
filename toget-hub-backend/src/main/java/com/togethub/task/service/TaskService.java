package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Task;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskDetailResponse;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.repository.StatusRepository;
import com.togethub.task.repository.TaskRepository;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CommentRepository commentRepository;
    private final StatusRepository statusRepository;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    // [C] Create - 태스크 생성
    @Transactional
    public TaskResponse createTask(Long projectId, Long creatorId, TaskCreateRequest request) {
        if (!projectRepository.existsById(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트를 찾을 수 없습니다. id=" + projectId);
        }
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, creatorId)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 태스크를 생성할 수 있습니다.");
        }
        validateAssignee(projectId, request.assigneeId());

        Long statusId = request.statusId() != null
                ? request.statusId()
                : resolveDefaultStatusId(projectId);

        Task task = Task.builder()
                .projectId(projectId)
                .creatorId(creatorId)
                .assigneeId(request.assigneeId())       // getAssigneeId() -> assigneeId()
                .title(request.title())                 // getTitle() -> title()
                .description(request.description())     // getDescription() -> description()
                .statusId(statusId)
                .dueDate(request.dueDate())              // 미설정 시 null 그대로 저장 (ERD 스펙)
                .build();

        return TaskResponse.from(taskRepository.save(task));
    }

    // [R] Read - 단건 상세 조회 (댓글 목록 포함)
    public TaskDetailResponse getTask(Long projectId, Long taskId, String requesterEmail) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트를 찾을 수 없습니다. id=" + projectId));

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."));

        boolean isProjectMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, requester.getId());
        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspacesIdAndUserId(project.getWorkspace().getId(), requester.getId());

        // 워크스페이스에 속해있되 프로젝트 소속이 아닌 멤버는 조회(Read)까지는 허용, 그 외엔 차단
        if (!isProjectMember && !isWorkspaceMember) {
            throw new CustomException(HttpStatus.FORBIDDEN, "권한이 없습니다.");
        }

        Task task = findTaskInProjectOrThrow(projectId, taskId);

        List<CommentResponse> comments = commentRepository.findAllWithAuthorAndParentByTaskId(taskId).stream()
                .map(CommentResponse::from)
                .toList();

        return TaskDetailResponse.of(task, comments);
    }

    // [R] Read - 프로젝트별 태스크 전체 조회 (statusId로 필터링 가능)
    public List<TaskResponse> getTasksByProject(Long projectId, Long statusId, String requesterEmail) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트를 찾을 수 없습니다. id=" + projectId));

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."));

        boolean isProjectMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, requester.getId());
        boolean isWorkspaceMember = workspaceMemberRepository.existsByWorkspacesIdAndUserId(project.getWorkspace().getId(), requester.getId());

        // 워크스페이스에 속해있되 프로젝트 소속이 아닌 멤버는 조회(Read)까지는 허용, 그 외엔 차단
        if (!isProjectMember && !isWorkspaceMember) {
            throw new CustomException(HttpStatus.FORBIDDEN, "권한이 없습니다.");
        }

        List<Task> tasks = statusId != null
                ? taskRepository.findByProjectIdAndStatusId(projectId, statusId)
                : taskRepository.findByProjectId(projectId);

        return java.util.stream.IntStream.range(0, tasks.size())
                .mapToObj(i -> TaskResponse.of(tasks.get(i), (long) (i + 1)))
                .toList();
    }

    // [U] Update - 태스크 수정
    @Transactional
    public TaskResponse updateTask(Long projectId, Long taskId, TaskUpdateRequest request) {
        Task task = findTaskInProjectOrThrow(projectId, taskId);
        validateAssignee(projectId, request.assigneeId());
        if (request.statusId() != null && !statusRepository.existsByIdAndProjectId(request.statusId(), projectId)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 상태입니다.");
        }

        // Record 적용으로 인해 Getter 메서드 호출명 변경
        task.update(
                request.title(),
                request.description(),
                request.assigneeId(),
                request.statusId(),
                request.dueDate()
        );

        return TaskResponse.from(task);
    }

    // [U] Update - 태스크 상태 변경 (칸반 드래그앤드롭 등)
    @Transactional
    public TaskResponse changeStatus(Long projectId, Long taskId, TaskStatusUpdateRequest request) {
        Task task = findTaskInProjectOrThrow(projectId, taskId);

        if (request.statusId() != null && !statusRepository.existsByIdAndProjectId(request.statusId(), projectId)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 상태입니다.");
        }

        task.changeStatus(request.statusId(), request.position());

        return TaskResponse.from(task);
    }

    // [D] Delete - 태스크 삭제 (생성자 또는 프로젝트 OWNER만 가능)
    @Transactional
    public void deleteTask(Long projectId, Long taskId, Long requesterId) {
        Task task = findTaskInProjectOrThrow(projectId, taskId);

        if (!isCreator(task, requesterId) && !isProjectOwner(projectId, requesterId)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "태스크 생성자 또는 프로젝트 OWNER만 삭제할 수 있습니다.");
        }

        taskRepository.delete(task);
    }

    // taskId로 조회 + 그 태스크가 실제로 URL의 projectId 소속인지까지 검증
    private Task findTaskInProjectOrThrow(Long projectId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 태스크를 찾을 수 없습니다. id=" + taskId));

        if (!task.getProjectId().equals(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트에 속한 태스크가 아닙니다.");
        }

        return task;
    }

    private boolean isCreator(Task task, Long requesterId) {
        return task.getCreatorId().equals(requesterId);
    }

    private boolean isProjectOwner(Long projectId, Long requesterId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트를 찾을 수 없습니다. id=" + projectId));
        return project.getOwner().getId().equals(requesterId);
    }

    // statusId 미지정 시 프로젝트 생성 시 만들어지는 기본 상태(해야할 일)로 채움
    private Long resolveDefaultStatusId(Long projectId) {
        return statusRepository.findFirstByProjectIdOrderByIdAsc(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.INTERNAL_SERVER_ERROR, "프로젝트에 기본 상태가 없습니다."))
                .getId();
    }

    // 담당자는 반드시 해당 프로젝트 멤버여야 함
    private void validateAssignee(Long projectId, Long assigneeId) {
        if (assigneeId == null) {
            return;
        }
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "담당자는 해당 프로젝트의 멤버여야 합니다.");
        }
    }
}
