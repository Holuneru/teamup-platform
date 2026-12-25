package com.teamup.service;

import com.teamup.dto.request.CreateVacancyRequest;
import com.teamup.dto.response.VacancyResponse;
import com.teamup.entity.Project;
import com.teamup.entity.ProjectVacancy;
import com.teamup.entity.Skill;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.ParticipationFormat;
import com.teamup.enums.VacancyStatus;
import com.teamup.exception.ForbiddenException;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.exception.SkillNotFoundException;
import com.teamup.mapper.VacancyMapper;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.ProjectVacancyRepository;
import com.teamup.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VacancyService {

    private final ProjectVacancyRepository vacancyRepository;
    private final ProjectApplicationRepository applicationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SkillRepository skillRepository;
    private final VacancyMapper vacancyMapper;

    @Transactional(readOnly = true)
    public List<VacancyResponse> getCatalog(
            String search,
            String skill,
            ParticipationFormat format
    ) {
        List<ProjectVacancy> vacancies = vacancyRepository
                .findByStatusOrderByCreatedAtDesc(VacancyStatus.OPEN);

        String query = normalize(search);
        String skillFilter = normalize(skill);

        List<ProjectVacancy> filtered = vacancies.stream()
                .filter(vacancy -> query == null
                        || containsIgnoreCase(vacancy.getTitle(), query)
                        || containsIgnoreCase(vacancy.getDescription(), query))
                .filter(vacancy -> skillFilter == null
                        || vacancy.getSkills().stream()
                        .anyMatch(item -> item.getName() != null
                                && item.getName().equalsIgnoreCase(skillFilter)))
                .filter(vacancy -> format == null
                        || vacancy.getParticipationFormat() == format)
                .toList();

        Map<Long, String> projectTitles = loadProjectTitles(filtered);

        return filtered.stream()
                .map(vacancy -> vacancyMapper.toResponse(
                        vacancy,
                        projectTitles.get(vacancy.getProjectId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public VacancyResponse getById(Long id) {
        ProjectVacancy vacancy = getVacancy(id);
        Project project = getProject(vacancy.getProjectId());

        if (vacancy.getStatus() == VacancyStatus.CLOSED && !canViewClosed(project)) {
            throw new ForbiddenException(
                    "Закрытая вакансия доступна только владельцу и участникам проекта"
            );
        }

        return vacancyMapper.toResponse(vacancy, project.getTitle());
    }

    @Transactional(readOnly = true)
    public List<VacancyResponse> getByProject(Long projectId) {
        Project project = getProject(projectId);
        Long userId = currentUserId();

        boolean includeClosed = isOwner(project, userId)
                || projectMemberRepository.existsByProjectIdAndUserId(projectId, userId);

        List<ProjectVacancy> vacancies = includeClosed
                ? vacancyRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                : vacancyRepository.findByProjectIdAndStatusOrderByCreatedAtDesc(
                        projectId,
                        VacancyStatus.OPEN
                );

        return vacancies.stream()
                .map(vacancy -> vacancyMapper.toResponse(vacancy, project.getTitle()))
                .toList();
    }

    @Transactional
    public VacancyResponse create(Long projectId, CreateVacancyRequest request) {
        Project project = getProject(projectId);
        assertOwner(project);

        ProjectVacancy vacancy = ProjectVacancy.builder()
                .projectId(projectId)
                .createdById(currentUserId())
                .title(normalizeTitle(request == null ? null : request.getTitle()))
                .description(normalize(request == null ? null : request.getDescription()))
                .participationFormat(request == null ? null : request.getParticipationFormat())
                .status(VacancyStatus.OPEN)
                .skills(resolveSkills(request == null ? null : request.getSkillIds()))
                .build();

        ProjectVacancy saved = vacancyRepository.save(vacancy);

        return vacancyMapper.toResponse(saved, project.getTitle());
    }

    @Transactional
    public VacancyResponse update(Long id, CreateVacancyRequest request) {
        ProjectVacancy vacancy = getVacancy(id);
        Project project = getProject(vacancy.getProjectId());
        assertOwner(project);

        vacancy.setTitle(normalizeTitle(request == null ? null : request.getTitle()));
        vacancy.setDescription(normalize(request == null ? null : request.getDescription()));
        vacancy.setParticipationFormat(
                request == null ? null : request.getParticipationFormat()
        );
        vacancy.setSkills(resolveSkills(request == null ? null : request.getSkillIds()));

        ProjectVacancy saved = vacancyRepository.save(vacancy);

        return vacancyMapper.toResponse(saved, project.getTitle());
    }

    @Transactional
    public VacancyResponse close(Long id) {
        ProjectVacancy vacancy = getVacancy(id);
        Project project = getProject(vacancy.getProjectId());
        assertOwner(project);

        if (vacancy.getStatus() != VacancyStatus.CLOSED) {
            vacancy.setStatus(VacancyStatus.CLOSED);
            vacancy.setClosedAt(LocalDateTime.now());
            vacancyRepository.save(vacancy);
        }

        return vacancyMapper.toResponse(vacancy, project.getTitle());
    }

    @Transactional
    public VacancyResponse reopen(Long id) {
        ProjectVacancy vacancy = getVacancy(id);
        Project project = getProject(vacancy.getProjectId());
        assertOwner(project);

        if (vacancy.getStatus() != VacancyStatus.OPEN) {
            vacancy.setStatus(VacancyStatus.OPEN);
            vacancy.setClosedAt(null);
            vacancyRepository.save(vacancy);
        }

        return vacancyMapper.toResponse(vacancy, project.getTitle());
    }

    @Transactional
    public void delete(Long id) {
        ProjectVacancy vacancy = getVacancy(id);
        Project project = getProject(vacancy.getProjectId());
        assertOwner(project);

        if (applicationRepository.existsByVacancyIdAndStatus(id, ApplicationStatus.PENDING)) {
            throw new RuntimeException(
                    "Нельзя удалить вакансию с активными откликами. Закройте вакансию."
            );
        }

        vacancyRepository.delete(vacancy);
    }

    private ProjectVacancy getVacancy(Long id) {
        return vacancyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Вакансия не найдена"));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
    }

    private boolean canViewClosed(Project project) {
        Long userId = currentUserId();
        return isOwner(project, userId)
                || projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
    }

    private boolean isOwner(Project project, Long userId) {
        return project.getOwner() != null
                && project.getOwner().getId() != null
                && project.getOwner().getId().equals(userId);
    }

    private void assertOwner(Project project) {
        if (!isOwner(project, currentUserId())) {
            throw new ForbiddenException("Только владелец может управлять вакансиями проекта");
        }
    }

    private Long currentUserId() {
        return (Long) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private Map<Long, String> loadProjectTitles(List<ProjectVacancy> vacancies) {
        Set<Long> projectIds = vacancies.stream()
                .map(ProjectVacancy::getProjectId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        if (projectIds.isEmpty()) {
            return Map.of();
        }

        return projectRepository.findAllById(projectIds).stream()
                .filter(project -> project.getId() != null && project.getTitle() != null)
                .collect(Collectors.toMap(
                        Project::getId,
                        Project::getTitle,
                        (first, second) -> first
                ));
    }

    private Set<Skill> resolveSkills(Set<Long> skillIds) {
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

    private String normalizeTitle(String value) {
        String trimmed = normalize(value);

        if (trimmed == null) {
            throw new RuntimeException("Укажите название вакансии");
        }

        if (trimmed.length() > 140) {
            throw new RuntimeException("Название вакансии не должно превышать 140 символов");
        }

        return trimmed;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }
}
