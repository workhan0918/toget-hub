package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.repository.LabelRepository;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Task;
import com.togethub.task.dto.request.TaskBulkDeleteRequest;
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

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final LabelRepository labelRepository;

    // 프로젝트 생성 시 자동으로 만들어지는 기본 상태 3종의 영문 별칭
    private static final Map<String, String> STATUS_ALIASES = Map.of(
            "TODO", "해야할 일",
            "IN_PROGRESS", "진행중",
            "DONE", "완료"
    );

    // TASK-01 태스크 생성
    @Transactional
    public TaskResponse createTask(Long projectId, String requesterEmail, TaskCreateRequest request) {
        Long creatorId = requireProjectMember(projectId, requesterEmail, "프로젝트 멤버만 태스크를 생성할 수 있습니다.").getId();
        validateAssignee(projectId, request.assigneeId());

        Long statusId = request.statusId() != null
                ? request.statusId()
                : resolveDefaultStatusId(projectId);
        List<Label> labels = resolveLabels(projectId, request.labelIds());

        Task task = Task.builder()
                .projectId(projectId)
                .creatorId(creatorId)
                .assigneeId(request.assigneeId())       // getAssigneeId() -> assigneeId()
                .title(request.title())                 // getTitle() -> title()
                .description(request.description())     // getDescription() -> description()
                .statusId(statusId)
                .dueDate(request.dueDate())              // 미설정 시 null 그대로 저장 (ERD 스펙)
                .labels(new LinkedHashSet<>(labels))
                .build();

        return TaskResponse.from(taskRepository.save(task));
    }

    // TASK-03 태스크 상세 조회 (댓글 목록 포함)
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

    // TASK-02 태스크 목록 조회 (status로 필터링 가능)
    public List<TaskResponse> getTasksByProject(Long projectId, String status, String requesterEmail) {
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

        List<Task> tasks = status != null && !status.isBlank()
                ? taskRepository.findByProjectIdAndStatusId(projectId, resolveStatusId(projectId, status))
                : taskRepository.findByProjectId(projectId);

        Map<Long, Long> commentCounts = tasks.isEmpty()
                ? Map.of()
                : commentRepository.countByProjectId(projectId).stream()
                        .collect(Collectors.toMap(
                                CommentRepository.TaskCommentCount::getTaskId,
                                CommentRepository.TaskCommentCount::getCommentCount
                        ));

        return java.util.stream.IntStream.range(0, tasks.size())
                .mapToObj(i -> {
                    Task task = tasks.get(i);
                    return TaskResponse.of(
                            task,
                            (long) (i + 1),
                            commentCounts.getOrDefault(task.getId(), 0L)
                    );
                })
                .toList();
    }

    // TASK-04 태스크 수정
    @Transactional
    public TaskResponse updateTask(Long projectId, Long taskId, String requesterEmail, TaskUpdateRequest request) {
        requireProjectMember(projectId, requesterEmail, "프로젝트 멤버만 태스크를 수정할 수 있습니다.");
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
        if (request.labelIds() != null) {
            task.replaceLabels(resolveLabels(projectId, request.labelIds()));
        }

        return TaskResponse.from(task);
    }

    // TASK-05 태스크 상태 변경 (칸반 드래그앤드롭 등)
    @Transactional
    public TaskResponse changeStatus(Long projectId, Long taskId, String requesterEmail, TaskStatusUpdateRequest request) {
        requireProjectMember(projectId, requesterEmail, "프로젝트 멤버만 태스크 상태를 변경할 수 있습니다.");
        Task task = findTaskInProjectOrThrow(projectId, taskId);

        Long targetStatusId = request.statusId();
        if (targetStatusId != null) {
            if (!statusRepository.existsByIdAndProjectId(targetStatusId, projectId)) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 상태입니다.");
            }
        } else if (request.status() != null) {
            targetStatusId = resolveStatusId(projectId, request.status());
        }

        task.changeStatus(targetStatusId, request.position());

        return TaskResponse.from(task);
    }

    // TASK-06 태스크 삭제 (생성자 또는 프로젝트 OWNER만 가능)
    @Transactional
    public void deleteTask(Long projectId, Long taskId, String requesterEmail) {
        Long requesterId = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."))
                .getId();
        Task task = findTaskInProjectOrThrow(projectId, taskId);

        if (!isCreator(task, requesterId) && !isProjectOwner(projectId, requesterId)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "태스크 생성자 또는 프로젝트 OWNER만 삭제할 수 있습니다.");
        }

        commentRepository.deleteAllByTaskId(taskId);
        taskRepository.delete(task);
    }

    // 숫자면 statusId, 아니면 상태 이름(TODO/IN_PROGRESS/DONE 별칭 포함)으로 해당 프로젝트의 상태 id를 찾는다
    private Long resolveStatusId(Long projectId, String statusKey) {
        String key = statusKey.trim();

        if (key.matches("\\d{1,18}")) {
            Long statusId = Long.valueOf(key);
            if (!statusRepository.existsByIdAndProjectId(statusId, projectId)) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 상태입니다.");
            }
            return statusId;
        }

        String name = STATUS_ALIASES.getOrDefault(key.toUpperCase(), key);
        return statusRepository.findFirstByProjectIdAndNameOrderByIdAsc(projectId, name)
                .orElseThrow(() -> new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 상태입니다."))
                .getId();
    }

    // 프로젝트 존재 + 요청자가 프로젝트 멤버인지 검증 (요청자는 JWT 이메일 기준)
    private User requireProjectMember(Long projectId, String requesterEmail, String forbiddenMessage) {
        if (!projectRepository.existsById(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트를 찾을 수 없습니다. id=" + projectId);
        }
        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "유저를 찾을 수 없습니다."));
        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, requester.getId())) {
            throw new CustomException(HttpStatus.FORBIDDEN, forbiddenMessage);
        }
        return requester;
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

    private List<Label> resolveLabels(Long projectId, List<Long> labelIds) {
        if (labelIds == null || labelIds.isEmpty()) {
            return List.of();
        }

        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(labelIds);
        if (uniqueIds.size() != labelIds.size()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "중복된 라벨 ID는 포함할 수 없습니다.");
        }

        Map<Long, Label> labelsById = labelRepository.findAllInProject(projectId, uniqueIds).stream()
                .collect(Collectors.toMap(Label::getId, Function.identity()));

        if (labelsById.size() != uniqueIds.size()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "해당 프로젝트에 존재하지 않는 라벨이 포함되어 있습니다.");
        }

        return uniqueIds.stream()
                .map(labelsById::get)
                .toList();
    }

    // FRONT-02 태스크 다중 삭제
    @Transactional
    public void deleteTasks(
            Long projectId,
            String requesterEmail,
            TaskBulkDeleteRequest request
    ) {
        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "유저를 찾을 수 없습니다."
                ));

        if (request.taskIds().size() != new HashSet<>(request.taskIds()).size()) {
            throw new CustomException(
                    HttpStatus.BAD_REQUEST,
                    "중복된 태스크 ID는 포함할 수 없습니다."
            );
        }

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "해당 프로젝트를 찾을 수 없습니다. id=" + projectId
                ));
        List<Task> tasks = request.taskIds().stream()
                .map(taskId -> findTaskInProjectOrThrow(projectId, taskId))
                .toList();

        boolean isProjectOwner = project.getOwner().getId().equals(requester.getId());

        boolean hasNoDeletePermission = tasks.stream()
                .anyMatch(task ->
                        !isProjectOwner && !isCreator(task, requester.getId())
                );

        if (hasNoDeletePermission) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "태스크 생성자 또는 프로젝트 OWNER만 삭제할 수 있습니다."
            );
        }

        commentRepository.deleteAllByTaskIds(request.taskIds());
        taskRepository.deleteAll(tasks);
    }
}
