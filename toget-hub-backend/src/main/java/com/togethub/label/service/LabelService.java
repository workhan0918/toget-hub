package com.togethub.label.service;

import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.dto.request.LabelCreateRequest;
import com.togethub.label.dto.response.LabelResponse;
import com.togethub.label.repository.LabelRepository;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LabelService {

    private final LabelRepository labelRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    // LABEL-01 라벨 생성
    @Transactional
    public LabelResponse create(Long projectId, String requesterEmail, LabelCreateRequest request) {
        Project project = getProject(projectId);

        if (!projectMemberRepository.existsByProjectIdAndUserEmail(projectId, requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 라벨을 생성할 수 있습니다.");
        }

        Label label = new Label(project, request.name(), request.color());

        return LabelResponse.from(labelRepository.save(label));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "프로젝트를 찾을 수 없습니다."
                ));
    }
}
