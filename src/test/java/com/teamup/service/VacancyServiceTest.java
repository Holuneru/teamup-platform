package com.teamup.service;

import com.teamup.dto.request.CreateVacancyRequest;
import com.teamup.dto.response.VacancyResponse;
import com.teamup.entity.Project;
import com.teamup.entity.ProjectVacancy;
import com.teamup.entity.Skill;
import com.teamup.entity.User;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.ParticipationFormat;
import com.teamup.enums.VacancyStatus;
import com.teamup.exception.ForbiddenException;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.exception.SkillNotFoundException;
import com.teamup.mapper.SkillMapper;
import com.teamup.mapper.VacancyMapper;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.ProjectVacancyRepository;
import com.teamup.repository.SkillRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VacancyServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long OUTSIDER_ID = 3L;
    private static final Long PROJECT_ID = 10L;
    private static final Long VACANCY_ID = 20L;
    private static final Long JAVA_SKILL_ID = 5L;
    private static final Long REACT_SKILL_ID = 6L;

    private ProjectVacancyRepository vacancyRepository;
    private ProjectApplicationRepository applicationRepository;
    private ProjectRepository projectRepository;
    private ProjectMemberRepository projectMemberRepository;
    private SkillRepository skillRepository;
    private VacancyService service;

    @BeforeEach
    void setUp() {
        vacancyRepository = mock(ProjectVacancyRepository.class);
        applicationRepository = mock(ProjectApplicationRepository.class);
        projectRepository = mock(ProjectRepository.class);
        projectMemberRepository = mock(ProjectMemberRepository.class);
        skillRepository = mock(SkillRepository.class);

        service = new VacancyService(
                vacancyRepository,
                applicationRepository,
                projectRepository,
                projectMemberRepository,
                skillRepository,
                new VacancyMapper(new SkillMapper())
        );

        authenticateAs(OWNER_ID);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createByOwnerStoresNormalizedFieldsAndSkills() {
        Skill java = skill(JAVA_SKILL_ID, "Java");
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(skillRepository.findAllById(any())).thenReturn(List.of(java));
        when(vacancyRepository.save(any(ProjectVacancy.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("  Backend-разработчик  ");
        request.setDescription("  Пишем API  ");
        request.setParticipationFormat(ParticipationFormat.ONLINE);
        request.setSkillIds(Set.of(JAVA_SKILL_ID));

        VacancyResponse response = service.create(PROJECT_ID, request);

        ArgumentCaptor<ProjectVacancy> captor = ArgumentCaptor.forClass(ProjectVacancy.class);
        verify(vacancyRepository).save(captor.capture());

        ProjectVacancy saved = captor.getValue();
        assertEquals(PROJECT_ID, saved.getProjectId());
        assertEquals(OWNER_ID, saved.getCreatedById());
        assertEquals("Backend-разработчик", saved.getTitle());
        assertEquals("Пишем API", saved.getDescription());
        assertEquals(ParticipationFormat.ONLINE, saved.getParticipationFormat());
        assertEquals(VacancyStatus.OPEN, saved.getStatus());
        assertEquals(Set.of(java), saved.getSkills());

        assertEquals("Backend-разработчик", response.getTitle());
        assertEquals("Test project", response.getProjectTitle());
        assertEquals(VacancyStatus.OPEN, response.getStatus());
        assertEquals(1, response.getSkills().size());
        assertEquals("Java", response.getSkills().get(0).getName());
    }

    @Test
    void nonOwnerCannotCreateVacancy() {
        authenticateAs(MEMBER_ID);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("Backend-разработчик");

        assertThrows(ForbiddenException.class, () -> service.create(PROJECT_ID, request));

        verify(vacancyRepository, never()).save(any(ProjectVacancy.class));
        verifyNoInteractions(skillRepository);
    }

    @Test
    void createForUnknownProjectIsRejected() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("Backend-разработчик");

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.create(PROJECT_ID, request)
        );

        verifyNoInteractions(vacancyRepository, skillRepository);
    }

    @Test
    void createWithUnknownSkillIsRejected() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(skillRepository.findAllById(any())).thenReturn(List.of());

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("Backend-разработчик");
        request.setSkillIds(Set.of(JAVA_SKILL_ID));

        assertThrows(SkillNotFoundException.class, () -> service.create(PROJECT_ID, request));

        verify(vacancyRepository, never()).save(any(ProjectVacancy.class));
    }

    @Test
    void ownerCanUpdateVacancy() {
        Skill java = skill(JAVA_SKILL_ID, "Java");
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(skillRepository.findAllById(any())).thenReturn(List.of(java));
        when(vacancyRepository.save(vacancy)).thenReturn(vacancy);

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("  Fullstack-разработчик  ");
        request.setDescription("  Новое описание  ");
        request.setParticipationFormat(ParticipationFormat.BOTH);
        request.setSkillIds(Set.of(JAVA_SKILL_ID));

        VacancyResponse response = service.update(VACANCY_ID, request);

        assertEquals("Fullstack-разработчик", vacancy.getTitle());
        assertEquals("Новое описание", vacancy.getDescription());
        assertEquals(ParticipationFormat.BOTH, vacancy.getParticipationFormat());
        assertEquals(Set.of(java), vacancy.getSkills());
        assertEquals(VacancyStatus.OPEN, vacancy.getStatus());
        assertEquals("Fullstack-разработчик", response.getTitle());
        verify(vacancyRepository).save(vacancy);
    }

    @Test
    void nonOwnerCannotUpdateVacancy() {
        authenticateAs(MEMBER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        CreateVacancyRequest request = new CreateVacancyRequest();
        request.setTitle("Чужая вакансия");

        assertThrows(ForbiddenException.class, () -> service.update(VACANCY_ID, request));

        verify(vacancyRepository, never()).save(any(ProjectVacancy.class));
        verifyNoInteractions(skillRepository);
    }

    @Test
    void ownerClosesVacancy() {
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(vacancyRepository.save(vacancy)).thenReturn(vacancy);

        VacancyResponse response = service.close(VACANCY_ID);

        assertEquals(VacancyStatus.CLOSED, vacancy.getStatus());
        assertNotNull(vacancy.getClosedAt());
        assertEquals(VacancyStatus.CLOSED, response.getStatus());
        assertNotNull(response.getClosedAt());
        verify(vacancyRepository).save(vacancy);
    }

    @Test
    void ownerReopensClosedVacancy() {
        ProjectVacancy vacancy = vacancy(VacancyStatus.CLOSED);
        vacancy.setClosedAt(LocalDateTime.now().minusDays(1));
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(vacancyRepository.save(vacancy)).thenReturn(vacancy);

        VacancyResponse response = service.reopen(VACANCY_ID);

        assertEquals(VacancyStatus.OPEN, vacancy.getStatus());
        assertNull(vacancy.getClosedAt());
        assertEquals(VacancyStatus.OPEN, response.getStatus());
        assertNull(response.getClosedAt());
        verify(vacancyRepository).save(vacancy);
    }

    @Test
    void nonOwnerCannotCloseVacancy() {
        authenticateAs(MEMBER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        assertThrows(ForbiddenException.class, () -> service.close(VACANCY_ID));

        verify(vacancyRepository, never()).save(any(ProjectVacancy.class));
    }

    @Test
    void catalogReturnsOpenVacanciesMatchingSearchSkillAndFormat() {
        Skill java = skill(JAVA_SKILL_ID, "Java");
        Skill react = skill(REACT_SKILL_ID, "React");
        ProjectVacancy backend = vacancy(VacancyStatus.OPEN);
        backend.setTitle("Backend-разработчик");
        backend.setDescription("Пишем API");
        backend.setParticipationFormat(ParticipationFormat.ONLINE);
        backend.setSkills(new HashSet<>(Set.of(java)));

        ProjectVacancy designer = vacancy(VacancyStatus.OPEN);
        designer.setId(21L);
        designer.setTitle("UI/UX-дизайнер");
        designer.setDescription("Проектируем интерфейсы");
        designer.setParticipationFormat(ParticipationFormat.OFFLINE);
        designer.setSkills(new HashSet<>(Set.of(react)));

        when(vacancyRepository.findByStatusOrderByCreatedAtDesc(VacancyStatus.OPEN))
                .thenReturn(List.of(backend, designer));
        when(projectRepository.findAllById(any())).thenReturn(List.of(project()));

        List<VacancyResponse> response = service.getCatalog(
                "  api  ",
                "java",
                ParticipationFormat.ONLINE
        );

        assertEquals(1, response.size());
        assertEquals(VACANCY_ID, response.get(0).getId());
        assertEquals("Test project", response.get(0).getProjectTitle());
        verify(vacancyRepository).findByStatusOrderByCreatedAtDesc(VacancyStatus.OPEN);
    }

    @Test
    void catalogIgnoresBlankFilters() {
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        when(vacancyRepository.findByStatusOrderByCreatedAtDesc(VacancyStatus.OPEN))
                .thenReturn(List.of(vacancy));
        when(projectRepository.findAllById(any())).thenReturn(List.of(project()));

        List<VacancyResponse> response = service.getCatalog("   ", " ", null);

        assertEquals(1, response.size());
        assertEquals(VACANCY_ID, response.get(0).getId());
    }

    @Test
    void openVacancyIsAvailableToAnyAuthenticatedUser() {
        authenticateAs(OUTSIDER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        VacancyResponse response = service.getById(VACANCY_ID);

        assertEquals(VacancyStatus.OPEN, response.getStatus());
        assertEquals("Test project", response.getProjectTitle());
        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void closedVacancyIsHiddenFromOutsider() {
        authenticateAs(OUTSIDER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.CLOSED)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, OUTSIDER_ID))
                .thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.getById(VACANCY_ID));
    }

    @Test
    void closedVacancyIsAvailableToOwner() {
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.CLOSED)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        VacancyResponse response = service.getById(VACANCY_ID);

        assertEquals(VacancyStatus.CLOSED, response.getStatus());
        verifyNoInteractions(projectMemberRepository);
    }

    @Test
    void closedVacancyIsAvailableToProjectMember() {
        authenticateAs(MEMBER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.CLOSED)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(true);

        VacancyResponse response = service.getById(VACANCY_ID);

        assertEquals(VacancyStatus.CLOSED, response.getStatus());
    }

    @Test
    void projectVacanciesIncludeClosedForOwnerAndOnlyOpenForOutsider() {
        ProjectVacancy open = vacancy(VacancyStatus.OPEN);
        ProjectVacancy closed = vacancy(VacancyStatus.CLOSED);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(vacancyRepository.findByProjectIdOrderByCreatedAtDesc(PROJECT_ID))
                .thenReturn(List.of(open, closed));
        when(vacancyRepository.findByProjectIdAndStatusOrderByCreatedAtDesc(
                PROJECT_ID,
                VacancyStatus.OPEN
        )).thenReturn(List.of(open));

        List<VacancyResponse> ownerResponse = service.getByProject(PROJECT_ID);
        assertEquals(2, ownerResponse.size());

        authenticateAs(OUTSIDER_ID);
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, OUTSIDER_ID))
                .thenReturn(false);

        List<VacancyResponse> outsiderResponse = service.getByProject(PROJECT_ID);
        assertEquals(1, outsiderResponse.size());
        assertEquals(VacancyStatus.OPEN, outsiderResponse.get(0).getStatus());
    }

    @Test
    void deleteIsBlockedByPendingApplications() {
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(applicationRepository.existsByVacancyIdAndStatus(
                VACANCY_ID,
                ApplicationStatus.PENDING
        )).thenReturn(true);

        assertThrows(RuntimeException.class, () -> service.delete(VACANCY_ID));

        verify(vacancyRepository, never()).delete(any(ProjectVacancy.class));
    }

    @Test
    void deleteIsAllowedWithoutPendingApplications() {
        ProjectVacancy vacancy = vacancy(VacancyStatus.OPEN);
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.of(vacancy));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(applicationRepository.existsByVacancyIdAndStatus(
                VACANCY_ID,
                ApplicationStatus.PENDING
        )).thenReturn(false);

        service.delete(VACANCY_ID);

        verify(vacancyRepository).delete(vacancy);
    }

    @Test
    void nonOwnerCannotDeleteVacancy() {
        authenticateAs(MEMBER_ID);
        when(vacancyRepository.findById(VACANCY_ID))
                .thenReturn(Optional.of(vacancy(VacancyStatus.OPEN)));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        assertThrows(ForbiddenException.class, () -> service.delete(VACANCY_ID));

        verifyNoInteractions(applicationRepository);
        verify(vacancyRepository, never()).delete(any(ProjectVacancy.class));
    }

    @Test
    void unknownVacancyIsRejected() {
        when(vacancyRepository.findById(VACANCY_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getById(VACANCY_ID));

        verifyNoInteractions(projectRepository);
    }

    private void authenticateAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(userId, "test", List.of())
        );
    }

    private static Project project() {
        return Project.builder()
                .id(PROJECT_ID)
                .title("Test project")
                .owner(User.builder().id(OWNER_ID).build())
                .build();
    }

    private static ProjectVacancy vacancy(VacancyStatus status) {
        return ProjectVacancy.builder()
                .id(VACANCY_ID)
                .projectId(PROJECT_ID)
                .createdById(OWNER_ID)
                .title("Backend-разработчик")
                .description("Пишем API")
                .participationFormat(ParticipationFormat.ONLINE)
                .status(status)
                .skills(new HashSet<>())
                .build();
    }

    private static Skill skill(Long id, String name) {
        return Skill.builder()
                .id(id)
                .name(name)
                .build();
    }
}
