package com.teamup.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teamup.dto.request.CreateApplicationRequest;
import com.teamup.dto.response.ApplicationResponse;
import com.teamup.dto.response.ProjectMemberResponse;
import com.teamup.dto.response.ResumeSnapshot;
import com.teamup.dto.response.UserShortResponse;
import com.teamup.entity.Project;
import com.teamup.entity.ProjectApplication;
import com.teamup.entity.ProjectVacancy;
import com.teamup.entity.Resume;
import com.teamup.entity.User;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.InvitationStatus;
import com.teamup.enums.NotificationType;
import com.teamup.enums.ResumeStatus;
import com.teamup.enums.VacancyStatus;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.mapper.ResumeMapper;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectInvitationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.ProjectVacancyRepository;
import com.teamup.repository.ResumeRepository;
import com.teamup.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProjectApplicationService {

    private static final List<ApplicationStatus> ACTIVE_STATUSES = List.of(ApplicationStatus.PENDING);

    private final ProjectApplicationRepository repository;
    private final ProjectInvitationRepository invitationRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectMemberService memberService;
    private final ProjectRepository projectRepository;
    private final ProjectVacancyRepository vacancyRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeMapper resumeMapper;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    // ===========================
    // APPLY
    // ===========================

    @Transactional
    public ApplicationResponse apply(Long projectId, CreateApplicationRequest request) {

        Long userId = currentUserId();

        Project project = projectRepository.findByIdWithOwner(projectId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Проект не найден")
                );


        if (Objects.equals(project.getOwner().getId(), userId)) {
            throw new RuntimeException("Владелец не может откликнуться на свой проект");
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new RuntimeException("Вы уже являетесь участником проекта");
        }

        repository.findTopByProjectIdAndUserIdAndVacancyIdIsNullOrderByCreatedAtDesc(projectId, userId)
                .filter(app -> app.getStatus() == ApplicationStatus.PENDING)
                .ifPresent(app -> {
                    throw new RuntimeException("Вы уже отправляли заявку на этот проект");
                });

        Resume resume = resolveResume(request, userId);

        ProjectApplication app = ProjectApplication.builder()
                .projectId(projectId)
                .userId(userId)
                .status(ApplicationStatus.PENDING)
                .resumeId(resume == null ? null : resume.getId())
                .resumeSnapshot(resume == null ? null : serializeSnapshot(resume))
                .coverLetter(normalize(request == null ? null : request.getCoverLetter()))
                .build();

        repository.save(app);

        User applicant = getUser(app.getUserId());

        notificationService.create(
                project.getOwner().getId(),
                userId,
                NotificationType.APPLICATION_RECEIVED,
                "Новая заявка на проект",
                applicantName(applicant) + " откликнулся(ась) на проект «" + project.getTitle() + "»",
                "/projects/" + projectId + "/manage"
        );

        return toResponse(app, project.getTitle());
    }

    @Transactional
    public ApplicationResponse applyToVacancy(Long vacancyId, CreateApplicationRequest request) {

        Long userId = currentUserId();

        ProjectVacancy vacancy = vacancyRepository.findById(vacancyId)
                .orElseThrow(() -> new ResourceNotFoundException("Вакансия не найдена"));

        if (vacancy.getStatus() != VacancyStatus.OPEN) {
            throw new RuntimeException("Вакансия закрыта, отклик невозможен");
        }

        Project project = projectRepository.findByIdWithOwner(vacancy.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));

        if (Objects.equals(project.getOwner().getId(), userId)) {
            throw new RuntimeException("Владелец не может откликнуться на вакансию своего проекта");
        }

        if (projectMemberRepository.existsByProjectIdAndUserId(vacancy.getProjectId(), userId)) {
            throw new RuntimeException("Вы уже являетесь участником проекта");
        }

        if (repository.existsByVacancyIdAndUserIdAndStatus(
                vacancyId,
                userId,
                ApplicationStatus.PENDING
        )) {
            throw new RuntimeException("Вы уже откликнулись на эту вакансию");
        }

        if (request == null || request.getResumeId() == null) {
            throw new RuntimeException("Для отклика на вакансию нужно выбрать опубликованное резюме");
        }

        Resume resume = resolveResume(request, userId);

        ProjectApplication app = ProjectApplication.builder()
                .projectId(vacancy.getProjectId())
                .vacancyId(vacancy.getId())
                .userId(userId)
                .status(ApplicationStatus.PENDING)
                .resumeId(resume.getId())
                .resumeSnapshot(serializeSnapshot(resume))
                .coverLetter(normalize(request.getCoverLetter()))
                .build();

        repository.save(app);

        User applicant = getUser(app.getUserId());

        notificationService.create(
                project.getOwner().getId(),
                userId,
                NotificationType.APPLICATION_RECEIVED,
                "Новый отклик на вакансию",
                applicantName(applicant) + " откликнулся(ась) на вакансию «"
                        + vacancy.getTitle() + "» в проекте «" + project.getTitle() + "»",
                "/projects/" + vacancy.getProjectId() + "/manage"
        );

        return toResponse(app, project.getTitle(), vacancy.getTitle());
    }

    // ===========================
    // GET APPLICATIONS
    // ===========================

    public List<ApplicationResponse> getByProject(Long projectId) {
        return getByProject(projectId, null, null);
    }

    public List<ApplicationResponse> getByProject(Long projectId, ApplicationStatus status) {
        return getByProject(projectId, status, null);
    }

    public List<ApplicationResponse> getByProject(
            Long projectId,
            ApplicationStatus status,
            Long vacancyId
    ) {

        Project project = ensureProjectOwner(projectId);

        List<ProjectApplication> applications = status == null
                ? repository.findByProjectIdOrderByCreatedAtDesc(projectId)
                : repository.findByProjectIdAndStatusOrderByCreatedAtDesc(projectId, status);

        if (vacancyId != null) {
            applications = applications.stream()
                    .filter(app -> vacancyId.equals(app.getVacancyId()))
                    .toList();
        }

        return applications.stream()
                .map(app -> toResponse(app, project.getTitle()))
                .toList();
    }

    public List<ApplicationResponse> getMine() {
        return repository.findByUserIdOrderByCreatedAtDesc(currentUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ===========================
    // ACCEPT
    // ===========================

    @Transactional
    public ApplicationResponse accept(Long id) {

        ProjectApplication app = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена"));

        Project project = ensureProjectOwner(app.getProjectId());

        if (app.getStatus() != ApplicationStatus.PENDING) {
            throw new RuntimeException("Заявка уже обработана");
        }

        app.setStatus(ApplicationStatus.ACCEPTED);
        app.setUpdatedAt(LocalDateTime.now());

        repository.save(app);

        removeOtherActiveApplications(app);

        ProjectVacancy vacancy = app.getVacancyId() == null
                ? null
                : vacancyRepository.findById(app.getVacancyId()).orElse(null);
        String position = vacancy == null ? null : positionFromVacancy(vacancy);

        if (!projectMemberRepository.existsByProjectIdAndUserId(app.getProjectId(), app.getUserId())) {
            memberService.addMember(
                    app.getProjectId(),
                    app.getUserId(),
                    position
            );
        }

        invitationRepository.findByProjectIdAndUserId(app.getProjectId(), app.getUserId())
                .filter(invitation -> invitation.getStatus() == InvitationStatus.PENDING)
                .ifPresent(invitation -> {
                    invitation.setStatus(InvitationStatus.ACCEPTED);
                    invitationRepository.save(invitation);
                });

        notificationService.create(
                app.getUserId(),
                currentUserId(),
                NotificationType.APPLICATION_ACCEPTED,
                "Заявка принята",
                "Вас приняли в проект «" + project.getTitle() + "»",
                "/my-applications"
        );

        return toResponse(app, project.getTitle(), vacancy == null ? null : vacancy.getTitle());
    }

    // ===========================
    // REJECT
    // ===========================

    @Transactional
    public ApplicationResponse reject(Long id) {

        ProjectApplication app = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена"));

        Project project = ensureProjectOwner(app.getProjectId());

        if (app.getStatus() != ApplicationStatus.PENDING) {
            throw new RuntimeException("Заявка уже обработана");
        }

        app.setStatus(ApplicationStatus.REJECTED);
        app.setUpdatedAt(LocalDateTime.now());

        repository.save(app);

        notificationService.create(
                app.getUserId(),
                currentUserId(),
                NotificationType.APPLICATION_REJECTED,
                "Заявка отклонена",
                "Заявка на проект «" + project.getTitle() + "» отклонена",
                "/my-applications"
        );

        return toResponse(app, project.getTitle());
    }

    // ===========================
    // MEMBERS
    // ===========================

    public List<ProjectMemberResponse> getMembers(Long projectId) {

        ensureProjectAccess(projectId);

        return projectMemberRepository.findByProjectId(projectId)
                .stream()
                .map(member -> {

                    User user = getUser(member.getUserId());

                    return ProjectMemberResponse.builder()
                            .id(user.getId())
                            .firstName(user.getFirstName())
                            .lastName(user.getLastName())
                            .avatarUrl(user.getAvatarUrl())
                            .role(member.getRole())
                            .position(member.getPosition())
                            .build();

                })
                .toList();
    }

    @Transactional
    public void delete(Long id) {
        ProjectApplication app = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена"));

        Long userId = currentUserId();
        if (!app.getUserId().equals(userId)) {
            ensureProjectOwner(app.getProjectId());
        }

        repository.delete(app);
    }

    private Long currentUserId() {
        return (Long) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private Project ensureProjectOwner(Long projectId) {
        Project project = projectRepository.findByIdWithOwner(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        if (!project.getOwner().getId().equals(currentUserId())) {
            throw new AccessDeniedException(
                    "Только владелец проекта может управлять заявками"
            );
        }
        return project;
    }

    private void ensureProjectAccess(Long projectId) {
        Project project = projectRepository.findByIdWithOwner(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Проект не найден"));
        Long userId = currentUserId();
        boolean isOwner = project.getOwner().getId().equals(userId);
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, userId);

        if (!isOwner && !isMember) {
            throw new AccessDeniedException(
                    "Доступ к команде проекта разрешен только владельцу и участникам"
            );
        }
    }

    private Resume resolveResume(CreateApplicationRequest request, Long userId) {

        if (request == null || request.getResumeId() == null) {
            return null;
        }

        Resume resume = resumeRepository.findById(request.getResumeId())
                .orElseThrow(() -> new ResourceNotFoundException("Резюме не найдено"));

        if (!resume.getUserId().equals(userId)) {
            throw new AccessDeniedException("Резюме принадлежит другому пользователю");
        }

        if (resume.getStatus() != ResumeStatus.PUBLISHED) {
            throw new RuntimeException("К отклику можно приложить только опубликованное резюме");
        }

        return resume;
    }

    private String serializeSnapshot(Resume resume) {
        try {
            return objectMapper.writeValueAsString(
                    ResumeSnapshot.from(resumeMapper.toResponse(resume))
            );
        } catch (JsonProcessingException exception) {
            throw new RuntimeException("Не удалось сохранить снимок резюме");
        }
    }

    private ResumeSnapshot parseSnapshot(String snapshot) {

        if (snapshot == null || snapshot.isBlank()) {
            return null;
        }

        try {
            return objectMapper.readValue(snapshot, ResumeSnapshot.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    private String applicantName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? "Пользователь" : name;
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String positionFromVacancy(ProjectVacancy vacancy) {
        String title = normalize(vacancy.getTitle());
        if (title == null) {
            return null;
        }
        if (title.length() > 100) {
            return title.substring(0, 100).trim();
        }
        return title;
    }

    private void removeOtherActiveApplications(ProjectApplication accepted) {

        List<ProjectApplication> activeApplications =
                repository.findByProjectIdAndUserIdAndStatusIn(
                        accepted.getProjectId(),
                        accepted.getUserId(),
                        ACTIVE_STATUSES
                );

        for (ProjectApplication active : activeApplications) {
            if (Objects.equals(active.getId(), accepted.getId())) {
                continue;
            }
            active.setStatus(ApplicationStatus.REMOVED);
            active.setUpdatedAt(LocalDateTime.now());
            repository.save(active);
        }

    }

    // ===========================
    // MAPPER
    // ===========================

    private ApplicationResponse toResponse(ProjectApplication app) {

        Project project = projectRepository.findById(app.getProjectId()).orElse(null);

        return toResponse(app, project == null ? null : project.getTitle());
    }

    private ApplicationResponse toResponse(ProjectApplication app, String projectTitle) {
        String vacancyTitle = app.getVacancyId() == null
                ? null
                : vacancyRepository.findById(app.getVacancyId())
                        .map(ProjectVacancy::getTitle)
                        .orElse(null);

        return toResponse(app, projectTitle, vacancyTitle);
    }

    private ApplicationResponse toResponse(
            ProjectApplication app,
            String projectTitle,
            String vacancyTitle
    ) {

        User user = getUser(app.getUserId());

        return ApplicationResponse.builder()
                .id(app.getId())
                .projectId(app.getProjectId())
                .projectTitle(projectTitle)
                .vacancyId(app.getVacancyId())
                .vacancyTitle(vacancyTitle)
                .applicant(
                        UserShortResponse.builder()
                                .id(user.getId())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .avatarUrl(user.getAvatarUrl())
                                .build()
                )
                .status(app.getStatus())
                .coverLetter(app.getCoverLetter())
                .resume(parseSnapshot(app.getResumeSnapshot()))
                .createdAt(app.getCreatedAt())
                .updatedAt(app.getUpdatedAt())
                .build();
    }
}
