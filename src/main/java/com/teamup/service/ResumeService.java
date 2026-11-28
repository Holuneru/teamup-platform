package com.teamup.service;

import com.teamup.dto.request.ResumeEducationRequest;
import com.teamup.dto.request.ResumeExperienceRequest;
import com.teamup.dto.request.ResumeProjectRequest;
import com.teamup.dto.request.ResumeRequest;
import com.teamup.dto.response.ResumeResponse;
import com.teamup.entity.Resume;
import com.teamup.entity.ResumeEducation;
import com.teamup.entity.ResumeExperience;
import com.teamup.entity.ResumeProject;
import com.teamup.entity.Skill;
import com.teamup.enums.ResumeStatus;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.exception.SkillNotFoundException;
import com.teamup.mapper.ResumeMapper;
import com.teamup.repository.ResumeRepository;
import com.teamup.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final SkillRepository skillRepository;
    private final ResumeMapper resumeMapper;

    @Transactional(readOnly = true)
    public ResumeResponse getMine() {
        return resumeMapper.toResponse(getMyResume());
    }

    @Transactional
    public ResumeResponse save(ResumeRequest request) {

        Resume resume = resumeRepository.findByUserId(currentUserId())
                .orElseGet(() -> Resume.builder()
                        .userId(currentUserId())
                        .status(ResumeStatus.DRAFT)
                        .build());

        resume.setDesiredRole(normalize(request.getDesiredRole()));
        resume.setSummary(normalize(request.getSummary()));
        resume.setParticipationFormat(request.getParticipationFormat());
        resume.setAvailability(normalize(request.getAvailability()));
        resume.setGithubUrl(normalize(request.getGithubUrl()));
        resume.setPortfolioUrl(normalize(request.getPortfolioUrl()));
        resume.setSkills(resolveSkills(request.getSkillIds()));

        replaceExperiences(resume, request.getExperiences());
        replaceProjects(resume, request.getProjects());
        replaceEducation(resume, request.getEducation());

        resumeRepository.save(resume);

        return resumeMapper.toResponse(resume);
    }

    @Transactional
    public void deleteMine() {
        resumeRepository.delete(getMyResume());
    }

    @Transactional
    public ResumeResponse publish() {

        Resume resume = getMyResume();

        if (resume.getDesiredRole() == null || resume.getSummary() == null) {
            throw new RuntimeException(
                    "Для публикации заполните желаемую роль и раздел «О себе»"
            );
        }

        resume.setStatus(ResumeStatus.PUBLISHED);
        resumeRepository.save(resume);

        return resumeMapper.toResponse(resume);
    }

    @Transactional
    public ResumeResponse unpublish() {

        Resume resume = getMyResume();
        resume.setStatus(ResumeStatus.DRAFT);
        resumeRepository.save(resume);

        return resumeMapper.toResponse(resume);
    }

    private Resume getMyResume() {
        return resumeRepository.findByUserId(currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Резюме ещё не заполнено"));
    }

    private Long currentUserId() {
        return (Long) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private Set<Skill> resolveSkills(List<Long> skillIds) {

        if (skillIds == null || skillIds.isEmpty()) {
            return new HashSet<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        List<Skill> found = skillRepository.findAllById(uniqueIds);

        if (found.size() != uniqueIds.size()) {
            Set<Long> foundIds = new HashSet<>();
            found.forEach(skill -> foundIds.add(skill.getId()));
            Long missingId = uniqueIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .findFirst()
                    .orElseThrow();
            throw new SkillNotFoundException(missingId);
        }

        return new HashSet<>(found);
    }

    private void replaceExperiences(Resume resume, List<ResumeExperienceRequest> requests) {

        resume.getExperiences().clear();

        if (requests == null) {
            return;
        }

        for (int index = 0; index < requests.size(); index++) {
            ResumeExperienceRequest request = requests.get(index);
            resume.getExperiences().add(
                    ResumeExperience.builder()
                            .resume(resume)
                            .organization(request.getOrganization().trim())
                            .position(request.getPosition().trim())
                            .startPeriod(request.getStartPeriod())
                            .endPeriod(normalize(request.getEndPeriod()))
                            .description(normalize(request.getDescription()))
                            .sortOrder(index)
                            .build()
            );
        }
    }

    private void replaceProjects(Resume resume, List<ResumeProjectRequest> requests) {

        resume.getProjects().clear();

        if (requests == null) {
            return;
        }

        for (int index = 0; index < requests.size(); index++) {
            ResumeProjectRequest request = requests.get(index);
            resume.getProjects().add(
                    ResumeProject.builder()
                            .resume(resume)
                            .title(request.getTitle().trim())
                            .link(normalize(request.getLink()))
                            .role(normalize(request.getRole()))
                            .description(normalize(request.getDescription()))
                            .sortOrder(index)
                            .build()
            );
        }
    }

    private void replaceEducation(Resume resume, List<ResumeEducationRequest> requests) {

        resume.getEducation().clear();

        if (requests == null) {
            return;
        }

        for (int index = 0; index < requests.size(); index++) {
            ResumeEducationRequest request = requests.get(index);
            resume.getEducation().add(
                    ResumeEducation.builder()
                            .resume(resume)
                            .institution(request.getInstitution().trim())
                            .program(normalize(request.getProgram()))
                            .startPeriod(normalize(request.getStartPeriod()))
                            .endPeriod(normalize(request.getEndPeriod()))
                            .description(normalize(request.getDescription()))
                            .sortOrder(index)
                            .build()
            );
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
