package com.togethub.dashboard.service;

import com.togethub.common.exception.CustomException;
import com.togethub.dashboard.dto.response.AssigneeStatResponse;
import com.togethub.dashboard.dto.response.DashboardResponse;
import com.togethub.dashboard.dto.response.DueSoonTaskResponse;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Status;
import com.togethub.task.repository.StatusRepository;
import com.togethub.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final String DONE_STATUS_NAME = "완료";
    private static final long DUE_SOON_DAYS = 3L;

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final StatusRepository statusRepository;
    private final TaskRepository taskRepository;

    public DashboardResponse getDashboard(Long projectId, String requesterEmail) {
        validateProjectMember(projectId, requesterEmail);

        List<Status> statuses = statusRepository.findByProjectIdOrderByPosition(projectId);
        Map<Long, Long> taskCountByStatusId = taskRepository.countTasksByStatus(projectId).stream()
                .collect(Collectors.toMap(
                        TaskRepository.StatusTaskCount::getStatusId,
                        TaskRepository.StatusTaskCount::getTaskCount
                ));

        long totalTasks = taskCountByStatusId.values().stream()
                .mapToLong(Long::longValue)
                .sum();
        long doneTasks = statuses.stream()
                .filter(this::isDoneStatus)
                .mapToLong(status -> taskCountByStatusId.getOrDefault(status.getId(), 0L))
                .sum();

        Map<String, Long> statusStats = new LinkedHashMap<>();
        for (Status status : statuses) {
            statusStats.merge(
                    status.getName(),
                    taskCountByStatusId.getOrDefault(status.getId(), 0L),
                    Long::sum
            );
        }

        List<AssigneeStatResponse> assigneeStats = createAssigneeStats(projectId);
        List<DueSoonTaskResponse> dueSoonTasks = createDueSoonTasks(projectId, statuses);

        return new DashboardResponse(
                totalTasks,
                doneTasks,
                calculateProgressRate(doneTasks, totalTasks),
                statusStats,
                assigneeStats,
                dueSoonTasks
        );
    }

    private List<AssigneeStatResponse> createAssigneeStats(Long projectId) {
        Map<Long, Long> taskCountByAssigneeId = taskRepository.countTasksByAssignee(projectId).stream()
                .collect(Collectors.toMap(
                        TaskRepository.AssigneeTaskCount::getAssigneeId,
                        TaskRepository.AssigneeTaskCount::getTaskCount
                ));

        List<ProjectMember> projectMembers = projectMemberRepository.findByProjectIdWithUser(projectId);

        return projectMembers.stream()
                .map(projectMember -> new AssigneeStatResponse(
                        projectMember.getUser().getId(),
                        projectMember.getUser().getName(),
                        taskCountByAssigneeId.getOrDefault(projectMember.getUser().getId(), 0L)
                ))
                .toList();
    }

    private List<DueSoonTaskResponse> createDueSoonTasks(Long projectId, List<Status> statuses) {
        LocalDateTime from = LocalDateTime.now();
        LocalDateTime to = from.plusDays(DUE_SOON_DAYS);
        Set<Long> doneStatusIds = statuses.stream()
                .filter(this::isDoneStatus)
                .map(Status::getId)
                .collect(Collectors.toSet());

        return taskRepository.findDueSoonTasks(projectId, from, to).stream()
                .filter(task -> !doneStatusIds.contains(task.getStatusId()))
                .map(DueSoonTaskResponse::from)
                .toList();
    }

    private void validateProjectMember(Long projectId, String requesterEmail) {
        if (!projectRepository.existsById(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        if (!projectMemberRepository.existsByProjectIdAndUserEmail(projectId, requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 대시보드를 조회할 수 있습니다.");
        }
    }

    private boolean isDoneStatus(Status status) {
        return status.isSystemDefault() && DONE_STATUS_NAME.equals(status.getName());
    }

    private BigDecimal calculateProgressRate(long doneTasks, long totalTasks) {
        if (totalTasks == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(doneTasks)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTasks), 2, RoundingMode.HALF_UP);
    }
}
