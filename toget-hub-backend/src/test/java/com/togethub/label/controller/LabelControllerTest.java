package com.togethub.label.controller;

import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.domain.LabelColor;
import com.togethub.label.dto.request.LabelCreateRequest;
import com.togethub.label.dto.request.LabelUpdateRequest;
import com.togethub.label.dto.response.LabelResponse;
import com.togethub.label.repository.LabelRepository;
import com.togethub.label.service.LabelService;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabelControllerTest {

    @Mock
    private LabelRepository labelRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @InjectMocks
    private LabelService labelService;

    @Test
    @DisplayName("LABEL-01 프로젝트 멤버는 이름과 색상으로 라벨을 생성할 수 있다")
    void create() {
        // given
        Long projectId = 100L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        when(project.getId()).thenReturn(projectId);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, memberEmail))
                .thenReturn(true);
        when(labelRepository.save(any(Label.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LabelCreateRequest request = new LabelCreateRequest("긴급", LabelColor.RED);

        // when
        LabelResponse response = labelService.create(projectId, memberEmail, request);

        // then
        ArgumentCaptor<Label> labelCaptor = ArgumentCaptor.forClass(Label.class);
        verify(labelRepository).save(labelCaptor.capture());

        Label savedLabel = labelCaptor.getValue();
        assertEquals("긴급", savedLabel.getName());
        assertEquals(LabelColor.RED, savedLabel.getColor());
        assertSame(project, savedLabel.getProject());

        assertEquals("긴급", response.name());
        assertEquals(LabelColor.RED, response.color());
        assertEquals("#EF4444", response.colorHex());
    }

    @Test
    @DisplayName("LABEL-01 프로젝트 멤버가 아니면 라벨을 생성할 수 없다")
    void rejectCreateByNonMember() {
        // given
        Long projectId = 100L;
        String outsiderEmail = "outsider@test.com";

        Project project = mock(Project.class);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, outsiderEmail))
                .thenReturn(false);

        LabelCreateRequest request = new LabelCreateRequest("긴급", LabelColor.RED);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.create(projectId, outsiderEmail, request)
        );

        // then
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(labelRepository, never()).save(any(Label.class));
    }

    @Test
    @DisplayName("LABEL-01 존재하지 않는 프로젝트면 라벨을 생성할 수 없다")
    void rejectCreateWhenProjectNotFound() {
        // given
        Long projectId = 999L;
        String memberEmail = "member@test.com";

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        LabelCreateRequest request = new LabelCreateRequest("긴급", LabelColor.RED);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.create(projectId, memberEmail, request)
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(labelRepository, never()).save(any(Label.class));
    }

    @Test
    @DisplayName("LABEL-03 프로젝트 멤버는 라벨의 이름과 색상을 수정할 수 있다")
    void update() {
        // given
        Long projectId = 100L;
        Long labelId = 1L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        when(project.getId()).thenReturn(projectId);

        Label label = new Label(project, "기존 이름", LabelColor.RED);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(labelRepository.findById(labelId))
                .thenReturn(Optional.of(label));
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, memberEmail))
                .thenReturn(true);

        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.BLUE);

        // when
        LabelResponse response = labelService.update(projectId, labelId, memberEmail, request);

        // then
        assertEquals("긴급", label.getName());
        assertEquals(LabelColor.BLUE, label.getColor());

        assertEquals("긴급", response.name());
        assertEquals(LabelColor.BLUE, response.color());
        assertEquals("#3B82F6", response.colorHex());
    }

    @Test
    @DisplayName("LABEL-03 프로젝트 멤버가 아니면 라벨을 수정할 수 없다")
    void rejectUpdateByNonMember() {
        // given
        Long projectId = 100L;
        Long labelId = 1L;
        String outsiderEmail = "outsider@test.com";

        Project project = mock(Project.class);
        when(project.getId()).thenReturn(projectId);

        Label label = new Label(project, "기존 이름", LabelColor.RED);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(labelRepository.findById(labelId))
                .thenReturn(Optional.of(label));
        when(projectMemberRepository.existsByProjectIdAndUserEmail(projectId, outsiderEmail))
                .thenReturn(false);

        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.BLUE);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.update(projectId, labelId, outsiderEmail, request)
        );

        // then
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        assertEquals("기존 이름", label.getName());
        assertEquals(LabelColor.RED, label.getColor());
    }

    @Test
    @DisplayName("LABEL-03 존재하지 않는 라벨이면 수정할 수 없다")
    void rejectUpdateWhenLabelNotFound() {
        // given
        Long projectId = 100L;
        Long labelId = 999L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(labelRepository.findById(labelId))
                .thenReturn(Optional.empty());

        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.BLUE);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.update(projectId, labelId, memberEmail, request)
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("LABEL-017 존재하지 않는 프로젝트면 라벨을 수정할 수 없다")
    void rejectUpdateWhenProjectNotFound() {
        // given
        Long projectId = 999L;
        Long labelId = 1L;
        String memberEmail = "member@test.com";

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.BLUE);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.update(projectId, labelId, memberEmail, request)
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("프로젝트를 찾을 수 없습니다.", exception.getMessage());
        verify(labelRepository, never()).findById(labelId);
    }

    @Test
    @DisplayName("LABEL-03 다른 프로젝트 소속 라벨이면 수정할 수 없다")
    void rejectUpdateWhenLabelBelongsToAnotherProject() {
        // given
        Long projectId = 100L;
        Long otherProjectId = 200L;
        Long labelId = 1L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);

        Project otherProject = mock(Project.class);
        when(otherProject.getId()).thenReturn(otherProjectId);

        Label label = new Label(otherProject, "기존 이름", LabelColor.RED);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(labelRepository.findById(labelId))
                .thenReturn(Optional.of(label));

        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.BLUE);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> labelService.update(projectId, labelId, memberEmail, request)
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }
}
