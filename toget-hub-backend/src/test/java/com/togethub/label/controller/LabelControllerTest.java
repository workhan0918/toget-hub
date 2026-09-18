package com.togethub.label.controller;

import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.domain.LabelColor;
import com.togethub.label.dto.request.LabelCreateRequest;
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
}
