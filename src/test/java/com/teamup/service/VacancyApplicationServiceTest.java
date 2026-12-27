package com.teamup.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.teamup.dto.request.CreateApplicationRequest;
import com.teamup.dto.response.ApplicationResponse;
import com.teamup.entity.Project;
import com.teamup.entity.ProjectApplication;
import com.teamup.entity.ProjectVacancy;
import com.teamup.entity.Resume;
import com.teamup.entity.Skill;
import com.teamup.entity.User;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.NotificationType;
import com.teamup.enums.ResumeStatus;
import com.teamup.enums.VacancyStatus;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.mapper.ResumeMapper;
import com.teamup.mapper.SkillMapper;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectInvitationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.ProjectVacancyRepository;
import com.teamup.repository.ResumeRepository;
import com.teamup.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VacancyApplicationServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final Long APPLICANT_ID = 2L;
    private static final Long OTHER_USER_ID = 3L;
    private static final Long PROJECT_ID = 10L;
    private static final Long APPLICATION_ID = 20L;
    private static final Long RESUME_ID = 30L;
    private static final Long VACANCY_ID = 40L;

    private ProjectApplicationRepository applicationRepository;
    private ProjectInvitationRepository invitationRepository;
    private ProjectMemberRepository projectMemberRepository;
    private UserRepository userRepository;
    private ProjectMemberService memberService;
    private ProjectRepository projectRepository;
    private ProjectVacancyRepository vacancyRepository;
    private ResumeRepository resumeRepository;
    private NotificationService notificationService;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private ProjectApplicationService service;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ProjectApplicationRepository.class);
        invitationRepository = mock(ProjectInvitationRepository.class);
        projectMemberRepository = mock(ProjectMemberRepository.class);
        userRepository = mock(UserRepository.class);
        memberService = mock(ProjectMemberService.class);
        projectRepository = mock(ProjectRepository.class);
        vacancyRepository = mock(ProjectVacancyRepository.class);
        resumeRepository = mock(ResumeRepository.class);
        notificationService = mock(NotificationService.class);

        service = new ProjectApplicationService(
                applicationRepository,
                invitationRepository,
                projectMemberRepository,
                userRepository,
                memberService,
                projectRepository,
                vacancyRepository,
                resumeRepository,
                new ResumeMapper(new SkillMapper()),
                objectMapper,
                notificationService
        );

        authenticateAs(APPLICANT_ID);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void applyToVacancyStoresVacancyResumeSnapshotAndNotifiesOwner() throws Exception {

        prepareApply();
        when(resumeRepository.findById(RESUME_ID))
                .thenReturn(Optional.of(publishedResume(APPLICANT_ID)));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);
        request.setCoverLetter("  Хочу на роль  ");

        ApplicationResponse response = service.applyToVacancy(VACANCY_ID, request);

        ArgumentCaptor<ProjectApplication> captor =
                ArgumentCaptor.forClass(ProjectApplication.class);
        verify(applicationRepository).save(captor.capture());

        ProjectApplication saved = captor.getValue();
        assertEquals(PROJECT_ID, saved.getProjectId());
        assertEquals(VACANCY_ID, saved.getVacancyId());
        assertEquals(APPLICANT_ID, saved.getUserId());
        assertEquals(ApplicationStatus.PENDING, saved.getStatus());
        assertEquals(RESUME_ID, saved.getResumeId());
        assertEquals("Хочу на роль", saved.getCoverLetter());
        assertNotNull(saved.getResumeSnapshot());

        assertEquals("Test project", response.getProjectTitle());
        assertEquals(VACANCY_ID, response.getVacancyId());
        assertEquals("Backend-разработчик", response.getVacancyTitle());
        assertEquals(ApplicationStatus.PENDING, response.getStatus());
        assertNotNull(response.getResume());
        assertEquals("Backend-разработчик", response.getResume().getDesiredRole());

        verify(notificationService).create(
                eq(OWNER_ID),
                eq(APPLICANT_ID),
                eq(NotificationType.APPLICATION_RECEIVED),
                eq("Новый отклик на вакансию"),
                contains("Backend-разработчик"),
                eq("/projects/10/manage")
        );
    }

    @Test
    void applyToVacancyRequiresResumeId() {

        prepareApply();

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setCoverLetter("Хочу на роль");

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsNullRequest() {

        prepareApply();

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, null));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsDraftResume() {

        prepareApply();
        Resume draft = publishedResume(APPLICANT_ID);
        draft.setStatus(ResumeStatus.DRAFT);
        when(resumeRepository.findById(RESUME_ID)).thenReturn(Optional.of(draft));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsResumeOfAnotherUser() {

        prepareApply();
        when(resumeRepository.findById(RESUME_ID))
                .thenReturn(Optional.of(publishedResume(OTHER_USER_ID)));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(AccessDeniedException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsClosedVacancy() {

        prepareApply(VacancyStatus.CLOSED);

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsProjectOwner() {

        authenticateAs(OWNER_ID);
        prepareApply();

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsProjectMember() {

        prepareApply();
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(true);

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsDuplicatePendingApplication() {

        prepareApply();
        when(applicationRepository.existsByVacancyIdAndUserIdAndStatus(
                VACANCY_ID,
                APPLICANT_ID,
                ApplicationStatus.PENDING
        )).thenReturn(true);

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.applyToVacancy(VACANCY_ID, request));

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyToVacancyRejectsUnknownVacancy() {

        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.empty());

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.applyToVacancy(VACANCY_ID, request)
        );

        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void acceptVacancyApplicationAssignsVacancyTitleAsPosition() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = applicationWithVacancy(ApplicationStatus.PENDING);
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);

        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(application));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(invitationRepository.findByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.empty());
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationResponse response = service.accept(APPLICATION_ID);

        assertEquals(ApplicationStatus.ACCEPTED, response.getStatus());
        assertEquals(VACANCY_ID, response.getVacancyId());
        assertEquals("Backend-разработчик", response.getVacancyTitle());
        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, "Backend-разработчик");
    }

    @Test
    void acceptVacancyApplicationRemovesOtherPendingProjectApplication() {

        authenticateAs(OWNER_ID);
        ProjectApplication vacancyApplication = applicationWithVacancy(ApplicationStatus.PENDING);
        ProjectApplication ordinaryApplication = ProjectApplication.builder()
                .id(APPLICATION_ID + 1)
                .projectId(PROJECT_ID)
                .userId(APPLICANT_ID)
                .status(ApplicationStatus.PENDING)
                .build();

        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(vacancyApplication));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(invitationRepository.findByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.empty());
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.findByProjectIdAndUserIdAndStatusIn(
                PROJECT_ID,
                APPLICANT_ID,
                List.of(ApplicationStatus.PENDING)
        )).thenReturn(List.of(vacancyApplication, ordinaryApplication));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.accept(APPLICATION_ID);

        assertEquals(ApplicationStatus.ACCEPTED, vacancyApplication.getStatus());
        assertEquals(ApplicationStatus.REMOVED, ordinaryApplication.getStatus());
        assertNotNull(ordinaryApplication.getUpdatedAt());
        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, "Backend-разработчик");
        verify(applicationRepository).save(ordinaryApplication);
    }

    @Test
    void acceptVacancyApplicationTruncatesLongTitleForPosition() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = applicationWithVacancy(ApplicationStatus.PENDING);
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        vacancy.setTitle("Р".repeat(140));

        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(application));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(invitationRepository.findByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.empty());
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.accept(APPLICATION_ID);

        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, "Р".repeat(100));
    }

    @Test
    void ownerFiltersApplicationsByVacancyAndStatus() {

        authenticateAs(OWNER_ID);
        ProjectApplication vacancyApplication = applicationWithVacancy(ApplicationStatus.PENDING);
        ProjectApplication ordinaryApplication = ProjectApplication.builder()
                .id(APPLICATION_ID + 1)
                .projectId(PROJECT_ID)
                .userId(OTHER_USER_ID)
                .status(ApplicationStatus.PENDING)
                .build();

        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(applicationRepository.findByProjectIdOrderByCreatedAtDesc(PROJECT_ID))
                .thenReturn(List.of(vacancyApplication, ordinaryApplication));
        when(applicationRepository.findByProjectIdAndStatusOrderByCreatedAtDesc(
                PROJECT_ID,
                ApplicationStatus.PENDING
        )).thenReturn(List.of(vacancyApplication, ordinaryApplication));

        List<ApplicationResponse> allVacancyApplications =
                service.getByProject(PROJECT_ID, null, VACANCY_ID);
        assertEquals(1, allVacancyApplications.size());
        assertEquals(VACANCY_ID, allVacancyApplications.get(0).getVacancyId());
        assertEquals("Backend-разработчик", allVacancyApplications.get(0).getVacancyTitle());

        List<ApplicationResponse> pendingVacancyApplications =
                service.getByProject(PROJECT_ID, ApplicationStatus.PENDING, VACANCY_ID);
        assertEquals(1, pendingVacancyApplications.size());
        assertEquals(APPLICATION_ID, pendingVacancyApplications.get(0).getId());
    }

    @Test
    void myApplicationsIncludeVacancyDetails() {

        ProjectApplication vacancyApplication = applicationWithVacancy(ApplicationStatus.REJECTED);

        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(APPLICANT_ID))
                .thenReturn(List.of(vacancyApplication));
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));

        List<ApplicationResponse> applications = service.getMine();

        assertEquals(1, applications.size());
        assertEquals(VACANCY_ID, applications.get(0).getVacancyId());
        assertEquals("Backend-разработчик", applications.get(0).getVacancyTitle());
    }

    @Test
    void ordinaryApplicationHasNoVacancyFields() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = ProjectApplication.builder()
                .id(APPLICATION_ID)
                .projectId(PROJECT_ID)
                .userId(APPLICANT_ID)
                .status(ApplicationStatus.PENDING)
                .build();

        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(application));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(invitationRepository.findByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.empty());
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationResponse response = service.accept(APPLICATION_ID);

        assertNull(response.getVacancyId());
        assertNull(response.getVacancyTitle());
        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, null);
    }

    private void prepareApply() {
        prepareApply(VacancyStatus.OPEN);
    }

    private void prepareApply(VacancyStatus status) {
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(status)));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(applicationRepository.existsByVacancyIdAndUserIdAndStatus(
                VACANCY_ID,
                APPLICANT_ID,
                ApplicationStatus.PENDING
        )).thenReturn(false);
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> {
                    ProjectApplication saved = invocation.getArgument(0);
                    saved.setId(APPLICATION_ID);
                    return saved;
                });
    }

    private static ProjectVacancy vacancy(VacancyStatus status) {
        return ProjectVacancy.builder()
                .id(VACANCY_ID)
                .projectId(PROJECT_ID)
                .createdById(OWNER_ID)
                .title("Backend-разработчик")
                .status(status)
                .build();
    }

    private static ProjectApplication applicationWithVacancy(ApplicationStatus status) {
        return ProjectApplication.builder()
                .id(APPLICATION_ID)
                .projectId(PROJECT_ID)
                .vacancyId(VACANCY_ID)
                .userId(APPLICANT_ID)
                .status(status)
                .build();
    }

    private static Project project() {
        return Project.builder()
                .id(PROJECT_ID)
                .title("Test project")
                .owner(user(OWNER_ID))
                .build();
    }

    private static User user(Long id) {
        return User.builder()
                .id(id)
                .firstName("Иван")
                .lastName("Иванов")
                .build();
    }

    private static Resume publishedResume(Long userId) {
        Resume resume = Resume.builder()
                .id(RESUME_ID)
                .userId(userId)
                .status(ResumeStatus.PUBLISHED)
                .desiredRole("Backend-разработчик")
                .summary("Пишу на Java")
                .build();
        resume.getSkills().add(Skill.builder().id(1L).name("Java").build());
        return resume;
    }

    private static void authenticateAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(userId, "test", List.of())
        );
    }
}
