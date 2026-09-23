package com.togethub.label.service;

import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.dto.request.LabelCreateRequest;
import com.togethub.label.dto.request.LabelUpdateRequest;
import com.togethub.label.dto.response.LabelResponse;
import com.togethub.label.repository.LabelRepository;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    // LABEL-02 라벨 조회
    public List<LabelResponse> getLabels(Long projectId, String requesterEmail) {
        getProject(projectId);

        if (!projectMemberRepository.existsByProjectIdAndUserEmail(projectId, requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 라벨을 조회할 수 있습니다.");
        }

        return labelRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(LabelResponse::from)
                .toList();
    }

    // LABEL-03 라벨 수정
    @Transactional
    public LabelResponse update(Long projectId, Long labelId, String requesterEmail, LabelUpdateRequest request) {
        getProject(projectId);
        Label label = findLabelInProjectOrThrow(projectId, labelId);

        if (!projectMemberRepository.existsByProjectIdAndUserEmail(projectId, requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 라벨을 수정할 수 있습니다.");
        }

        label.update(request.name(), request.color());

        return LabelResponse.from(label);
    }

    // LABEL-04 라벨 삭제
    @Transactional
    public void delete(Long projectId, Long labelId, String requesterEmail) {
        getProject(projectId);

        if (!projectMemberRepository.existsByProjectIdAndUserEmail(projectId, requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "프로젝트 멤버만 라벨을 삭제할 수 있습니다.");
        }

        Label label = findLabelInProjectOrThrow(projectId, labelId);
        labelRepository.deleteTaskLinks(labelId);
        labelRepository.delete(label);
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "프로젝트를 찾을 수 없습니다."
                ));
    }

    // labelId로 조회 + 그 라벨이 실제로 URL의 projectId 소속인지까지 검증
    private Label findLabelInProjectOrThrow(Long projectId, Long labelId) {
        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 라벨을 찾을 수 없습니다. id=" + labelId));

        if (!label.getProject().getId().equals(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트에 속한 라벨이 아닙니다.");
        }

        return label;
    }
}
