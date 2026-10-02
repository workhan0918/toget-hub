package com.togethub.dashboard.service;

import com.togethub.auth.domain.User;
import com.togethub.common.exception.CustomException;
import com.togethub.dashboard.dto.response.DashboardResponse;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Status;
import com.togethub.task.domain.Task;
import com.togethub.task.repository.StatusRepository;
import com.togethub.task.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private StatusRepository statusRepository;

    @Mock
    private TaskRepository taskRepository;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(
                projectRepository,
                projectMemberRepository,
                statusRepository,
                taskRepository
        );
    }

    @Test
    @DisplayName("DASH-006 대시보드의 모든 통계 값을 정확하게 계산한다")
    void calculateDashboardStatisticsExactly() {
        Long projectId = 1L;
        String email = "member@example.com";
        Status todo = status(10L, "해야할 일", true);
        Status inProgress = status(20L, "진행중", true);
        Status done = status(30L, "완료", true);
        Status review = status(40L, "검토", false);

        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, email)).thenReturn(true);
        when(statusRepository.findByProjectIdOrderByPosition(projectId))
                .thenReturn(List.of(todo, inProgress, done, review));
        List<TaskRepository.StatusTaskCount> taskCounts = List.of(
                taskCount(10L, 1L),
                taskCount(20L, 1L),
                taskCount(30L, 2L)
        );
        when(taskRepository.countTasksByStatus(projectId)).thenReturn(taskCounts);
        ProjectMember firstMember = projectMember(1L, "주민형");
        ProjectMember secondMember = projectMember(2L, "한태우");
        when(projectMemberRepository.findByProjectIdWithUser(projectId))
                .thenReturn(List.of(firstMember, secondMember));
        TaskRepository.AssigneeTaskCount firstMemberTaskCount = assigneeTaskCount(1L, 3L);
        when(taskRepository.countTasksByAssignee(projectId))
                .thenReturn(List.of(firstMemberTaskCount));
        LocalDate activeDueDate = LocalDate.now().plusDays(1);
        LocalDate doneDueDate = LocalDate.now().plusDays(2);
        Task activeTask = task(100L, "대시보드 구현", 20L, activeDueDate);
        Task doneTask = task(200L, "완료된 작업", 30L, doneDueDate);
        when(taskRepository.findDueSoonTasks(
                eq(projectId),
                any(LocalDate.class),
                any(LocalDate.class)
        )).thenReturn(List.of(activeTask, doneTask));

        DashboardResponse response = dashboardService.getDashboard(projectId, email);

        assertEquals(4L, response.totalTasks());
        assertEquals(2L, response.doneTasks());
        assertEquals(new BigDecimal("50.00"), response.progressRate());
        assertEquals(1L, response.statusStats().get("해야할 일"));
        assertEquals(1L, response.statusStats().get("진행중"));
        assertEquals(2L, response.statusStats().get("완료"));
        assertEquals(0L, response.statusStats().get("검토"));
        assertEquals(2, response.assigneeStats().size());
        assertEquals(1L, response.assigneeStats().get(0).assigneeId());
        assertEquals("주민형", response.assigneeStats().get(0).assigneeName());
        assertEquals(3L, response.assigneeStats().get(0).taskCount());
        assertEquals(2L, response.assigneeStats().get(1).assigneeId());
        assertEquals("한태우", response.assigneeStats().get(1).assigneeName());
        assertEquals(0L, response.assigneeStats().get(1).taskCount());
        assertEquals(1, response.dueSoonTasks().size());
        assertEquals(100L, response.dueSoonTasks().get(0).taskId());
        assertEquals("대시보드 구현", response.dueSoonTasks().get(0).title());
        assertEquals(activeDueDate, response.dueSoonTasks().get(0).dueDate());

        ArgumentCaptor<LocalDate> fromCaptor = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<LocalDate> toCaptor = ArgumentCaptor.forClass(LocalDate.class);
        verify(taskRepository).findDueSoonTasks(eq(projectId), fromCaptor.capture(), toCaptor.capture());
        assertEquals(fromCaptor.getValue().plusDays(3), toCaptor.getValue());
    }

    @Test
    @DisplayName("DASH-002 태스크가 없는 프로젝트는 0개 기준 통계를 반환한다")
    void getDashboardWithNoTasks() {
        Long projectId = 1L;
        String email = "member@example.com";
        Status done = status(30L, "완료", true);

        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, email)).thenReturn(true);
        when(statusRepository.findByProjectIdOrderByPosition(projectId)).thenReturn(List.of(done));
        when(taskRepository.countTasksByStatus(projectId)).thenReturn(List.of());
        when(projectMemberRepository.findByProjectIdWithUser(projectId)).thenReturn(List.of());
        when(taskRepository.countTasksByAssignee(projectId)).thenReturn(List.of());
        when(taskRepository.findDueSoonTasks(
                eq(projectId),
                any(LocalDate.class),
                any(LocalDate.class)
        )).thenReturn(List.of());

        DashboardResponse response = dashboardService.getDashboard(projectId, email);

        assertEquals(0L, response.totalTasks());
        assertEquals(0L, response.doneTasks());
        assertEquals(new BigDecimal("0.00"), response.progressRate());
        assertEquals(0L, response.statusStats().get("완료"));
        assertEquals(List.of(), response.assigneeStats());
        assertEquals(List.of(), response.dueSoonTasks());
    }

    @Test
    @DisplayName("DASH-004 존재하지 않는 프로젝트는 404를 반환한다")
    void getDashboardForMissingProject() {
        when(projectRepository.existsById(999L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> dashboardService.getDashboard(999L, "member@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(projectMemberRepository, statusRepository, taskRepository);
    }

    @Test
    @DisplayName("DASH-003 프로젝트 비멤버가 조회하면 403을 반환한다")
    void getDashboardAsNonMember() {
        Long projectId = 1L;
        String email = "outsider@example.com";
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, email)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> dashboardService.getDashboard(projectId, email)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(statusRepository, taskRepository);
    }

    private Status status(Long id, String name, boolean systemDefault) {
        Status status = mock(Status.class);
        when(status.getId()).thenReturn(id);
        when(status.getName()).thenReturn(name);
        when(status.isSystemDefault()).thenReturn(systemDefault);
        return status;
    }

    private TaskRepository.StatusTaskCount taskCount(Long statusId, long count) {
        TaskRepository.StatusTaskCount projection = mock(TaskRepository.StatusTaskCount.class);
        when(projection.getStatusId()).thenReturn(statusId);
        when(projection.getTaskCount()).thenReturn(count);
        return projection;
    }

    private ProjectMember projectMember(Long userId, String userName) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        when(user.getName()).thenReturn(userName);

        ProjectMember projectMember = mock(ProjectMember.class);
        when(projectMember.getUser()).thenReturn(user);
        return projectMember;
    }

    private TaskRepository.AssigneeTaskCount assigneeTaskCount(Long assigneeId, long count) {
        TaskRepository.AssigneeTaskCount projection = mock(TaskRepository.AssigneeTaskCount.class);
        when(projection.getAssigneeId()).thenReturn(assigneeId);
        when(projection.getTaskCount()).thenReturn(count);
        return projection;
    }

    private Task task(Long id, String title, Long statusId, LocalDate dueDate) {
        return Task.builder()
                .id(id)
                .projectId(1L)
                .creatorId(1L)
                .title(title)
                .statusId(statusId)
                .dueDate(dueDate)
                .build();
    }
}
