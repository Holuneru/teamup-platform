package com.teamup.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.teamup.dto.request.CreateApplicationRequest;
import com.teamup.dto.response.ApplicationResponse;
import com.teamup.dto.response.ResumeSnapshot;
import com.teamup.entity.Project;
import com.teamup.entity.ProjectApplication;
import com.teamup.entity.Resume;
import com.teamup.entity.Skill;
import com.teamup.entity.User;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.NotificationType;
import com.teamup.enums.ResumeStatus;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectApplicationServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final Long APPLICANT_ID = 2L;
    private static final Long OTHER_USER_ID = 3L;
    private static final Long PROJECT_ID = 10L;
    private static final Long APPLICATION_ID = 20L;
    private static final Long RESUME_ID = 30L;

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
    void applyWithoutResumeCreatesApplicationWithoutSnapshot() {

        prepareApply();

        ApplicationResponse response = service.apply(PROJECT_ID, new CreateApplicationRequest());

        ArgumentCaptor<ProjectApplication> captor = ArgumentCaptor.forClass(ProjectApplication.class);
        verify(applicationRepository).save(captor.capture());

        ProjectApplication saved = captor.getValue();
        assertEquals(APPLICANT_ID, saved.getUserId());
        assertEquals(ApplicationStatus.PENDING, saved.getStatus());
        assertNull(saved.getResumeId());
        assertNull(saved.getResumeSnapshot());
        assertNull(saved.getCoverLetter());
        assertEquals("Test project", response.getProjectTitle());

        verify(notificationService).create(
                eq(OWNER_ID),
                eq(APPLICANT_ID),
                eq(NotificationType.APPLICATION_RECEIVED),
                anyString(),
                anyString(),
                eq("/projects/10/manage")
        );
    }

    @Test
    void applyWithPublishedResumeStoresSnapshot() throws Exception {

        prepareApply();
        when(resumeRepository.findById(RESUME_ID))
                .thenReturn(Optional.of(publishedResume(APPLICANT_ID)));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);
        request.setCoverLetter("  Буду полезен команде  ");

        service.apply(PROJECT_ID, request);

        ArgumentCaptor<ProjectApplication> captor = ArgumentCaptor.forClass(ProjectApplication.class);
        verify(applicationRepository).save(captor.capture());

        ProjectApplication saved = captor.getValue();
        assertEquals(RESUME_ID, saved.getResumeId());
        assertEquals("Буду полезен команде", saved.getCoverLetter());
        assertNotNull(saved.getResumeSnapshot());

        ResumeSnapshot snapshot = objectMapper.readValue(saved.getResumeSnapshot(), ResumeSnapshot.class);
        assertEquals("Backend-разработчик", snapshot.getDesiredRole());
        assertEquals("Пишу на Java", snapshot.getSummary());
        assertEquals(1, snapshot.getSkills().size());
        assertEquals("Java", snapshot.getSkills().get(0).getName());
        assertEquals(1, snapshot.getExperiences().size());
        assertEquals("Яндекс", snapshot.getExperiences().get(0).getOrganization());
        assertNotNull(snapshot.getCapturedAt());
    }

    @Test
    void applyRejectsDraftResume() {

        prepareApply();
        Resume draft = publishedResume(APPLICANT_ID);
        draft.setStatus(ResumeStatus.DRAFT);
        when(resumeRepository.findById(RESUME_ID)).thenReturn(Optional.of(draft));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(RuntimeException.class, () -> service.apply(PROJECT_ID, request));
        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyRejectsResumeOfAnotherUser() {

        prepareApply();
        when(resumeRepository.findById(RESUME_ID))
                .thenReturn(Optional.of(publishedResume(OTHER_USER_ID)));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        assertThrows(AccessDeniedException.class, () -> service.apply(PROJECT_ID, request));
        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void snapshotKeepsOldDataAfterResumeIsEdited() throws Exception {

        prepareApply();
        Resume resume = publishedResume(APPLICANT_ID);
        when(resumeRepository.findById(RESUME_ID)).thenReturn(Optional.of(resume));

        CreateApplicationRequest request = new CreateApplicationRequest();
        request.setResumeId(RESUME_ID);

        service.apply(PROJECT_ID, request);

        ArgumentCaptor<ProjectApplication> captor = ArgumentCaptor.forClass(ProjectApplication.class);
        verify(applicationRepository).save(captor.capture());
        String storedSnapshot = captor.getValue().getResumeSnapshot();

        resume.setSummary("Новое описание после отправки");
        resume.setDesiredRole("Другая роль");

        ResumeSnapshot snapshot = objectMapper.readValue(storedSnapshot, ResumeSnapshot.class);
        assertEquals("Пишу на Java", snapshot.getSummary());
        assertEquals("Backend-разработчик", snapshot.getDesiredRole());
    }

    @Test
    void applyRejectsDuplicatePendingApplication() {

        prepareApply();
        when(applicationRepository.findTopByProjectIdAndUserIdAndVacancyIdIsNullOrderByCreatedAtDesc(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.of(application(ApplicationStatus.PENDING)));

        assertThrows(RuntimeException.class, () -> service.apply(PROJECT_ID, null));
        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void applyAllowsNewApplicationAfterRejection() {

        prepareApply();
        when(applicationRepository.findTopByProjectIdAndUserIdAndVacancyIdIsNullOrderByCreatedAtDesc(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.of(application(ApplicationStatus.REJECTED)));

        service.apply(PROJECT_ID, null);

        ArgumentCaptor<ProjectApplication> captor = ArgumentCaptor.forClass(ProjectApplication.class);
        verify(applicationRepository).save(captor.capture());
        assertEquals(ApplicationStatus.PENDING, captor.getValue().getStatus());
    }

    @Test
    void acceptAddsMemberAndNotifiesApplicant() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = application(ApplicationStatus.PENDING);

        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));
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

        assertEquals(ApplicationStatus.ACCEPTED, response.getStatus());
        assertNotNull(response.getUpdatedAt());
        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, null);
        verify(notificationService).create(
                eq(APPLICANT_ID),
                eq(OWNER_ID),
                eq(NotificationType.APPLICATION_ACCEPTED),
                anyString(),
                anyString(),
                eq("/my-applications")
        );
    }

    @Test
    void acceptOrdinaryApplicationRemovesOtherActiveApplications() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = application(ApplicationStatus.PENDING);
        ProjectApplication vacancyApplication = ProjectApplication.builder()
                .id(APPLICATION_ID + 1)
                .projectId(PROJECT_ID)
                .vacancyId(40L)
                .userId(APPLICANT_ID)
                .status(ApplicationStatus.PENDING)
                .build();

        prepareAccept(application);
        when(applicationRepository.findByProjectIdAndUserIdAndStatusIn(
                PROJECT_ID,
                APPLICANT_ID,
                List.of(ApplicationStatus.PENDING)
        )).thenReturn(List.of(application, vacancyApplication));

        ApplicationResponse response = service.accept(APPLICATION_ID);

        assertEquals(ApplicationStatus.ACCEPTED, response.getStatus());
        assertEquals(ApplicationStatus.REMOVED, vacancyApplication.getStatus());
        assertNotNull(vacancyApplication.getUpdatedAt());
        verify(memberService).addMember(PROJECT_ID, APPLICANT_ID, null);
        verify(applicationRepository).save(vacancyApplication);
        verify(applicationRepository).findByProjectIdAndUserIdAndStatusIn(
                PROJECT_ID,
                APPLICANT_ID,
                List.of(ApplicationStatus.PENDING)
        );
    }

    @Test
    void acceptRejectsProcessedApplication() {

        authenticateAs(OWNER_ID);
        ProjectApplication removedApplication = application(ApplicationStatus.REMOVED);

        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(removedApplication));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));

        assertThrows(RuntimeException.class, () -> service.accept(APPLICATION_ID));

        verify(memberService, never()).addMember(any(), any(), any());
        verify(applicationRepository, never()).save(any(ProjectApplication.class));
    }

    @Test
    void rejectNotifiesApplicant() {

        authenticateAs(OWNER_ID);
        ProjectApplication application = application(ApplicationStatus.PENDING);

        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationResponse response = service.reject(APPLICATION_ID);

        assertEquals(ApplicationStatus.REJECTED, response.getStatus());
        verify(memberService, never()).addMember(any(), any(), any());
        verify(notificationService).create(
                eq(APPLICANT_ID),
                eq(OWNER_ID),
                eq(NotificationType.APPLICATION_REJECTED),
                anyString(),
                anyString(),
                eq("/my-applications")
        );
    }

    @Test
    void ownerSeesAllApplicationsAndCanFilterByStatus() {

        authenticateAs(OWNER_ID);
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));

        when(applicationRepository.findByProjectIdOrderByCreatedAtDesc(PROJECT_ID))
                .thenReturn(List.of(
                        application(ApplicationStatus.PENDING),
                        application(ApplicationStatus.ACCEPTED)
                ));

        List<ApplicationResponse> all = service.getByProject(PROJECT_ID);
        assertEquals(2, all.size());
        assertEquals("Test project", all.get(0).getProjectTitle());

        when(applicationRepository.findByProjectIdAndStatusOrderByCreatedAtDesc(
                PROJECT_ID,
                ApplicationStatus.ACCEPTED
        )).thenReturn(List.of(application(ApplicationStatus.ACCEPTED)));

        List<ApplicationResponse> accepted = service.getByProject(PROJECT_ID, ApplicationStatus.ACCEPTED);
        assertEquals(1, accepted.size());
        assertEquals(ApplicationStatus.ACCEPTED, accepted.get(0).getStatus());
    }

    @Test
    void userSeesOnlyOwnApplications() {

        ProjectApplication first = application(ApplicationStatus.PENDING);
        ProjectApplication second = ProjectApplication.builder()
                .id(APPLICATION_ID + 1)
                .projectId(PROJECT_ID + 1)
                .userId(APPLICANT_ID)
                .status(ApplicationStatus.REJECTED)
                .build();

        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(APPLICANT_ID))
                .thenReturn(List.of(first, second));
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(projectRepository.findById(PROJECT_ID + 1))
                .thenReturn(Optional.of(Project.builder()
                        .id(PROJECT_ID + 1)
                        .title("Second project")
                        .owner(user(OWNER_ID))
                        .build()));

        List<ApplicationResponse> applications = service.getMine();

        assertEquals(2, applications.size());
        assertEquals("Test project", applications.get(0).getProjectTitle());
        assertEquals("Second project", applications.get(1).getProjectTitle());
        verify(applicationRepository).findByUserIdOrderByCreatedAtDesc(APPLICANT_ID);
    }

    private void prepareApply() {
        when(projectRepository.findByIdWithOwner(PROJECT_ID))
                .thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, APPLICANT_ID))
                .thenReturn(false);
        when(applicationRepository.findTopByProjectIdAndUserIdAndVacancyIdIsNullOrderByCreatedAtDesc(PROJECT_ID, APPLICANT_ID))
                .thenReturn(Optional.empty());
        when(userRepository.findById(APPLICANT_ID)).thenReturn(Optional.of(user(APPLICANT_ID)));
        when(applicationRepository.save(any(ProjectApplication.class)))
                .thenAnswer(invocation -> {
                    ProjectApplication saved = invocation.getArgument(0);
                    saved.setId(APPLICATION_ID);
                    return saved;
                });
    }

    private void prepareAccept(ProjectApplication application) {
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
        resume.getExperiences().add(
                com.teamup.entity.ResumeExperience.builder()
                        .id(1L)
                        .resume(resume)
                        .organization("Яндекс")
                        .position("Стажёр")
                        .startPeriod("2024-06")
                        .sortOrder(0)
                        .build()
        );
        return resume;
    }

    private static ProjectApplication application(ApplicationStatus status) {
        return ProjectApplication.builder()
                .id(APPLICATION_ID)
                .projectId(PROJECT_ID)
                .userId(APPLICANT_ID)
                .status(status)
                .build();
    }

    private static void authenticateAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(userId, "test", List.of())
        );
    }
}
