package com.teamup.service;

import com.teamup.entity.Project;
import com.teamup.entity.ProjectApplication;
import com.teamup.entity.ProjectInvitation;
import com.teamup.entity.ProjectMember;
import com.teamup.entity.Skill;
import com.teamup.entity.User;
import com.teamup.dto.request.CreateProjectRequest;
import com.teamup.dto.request.UpdateMemberPositionRequest;
import com.teamup.dto.response.ProjectMemberResponse;
import com.teamup.dto.response.ProjectResponse;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.InvitationStatus;
import com.teamup.exception.ForbiddenException;
import com.teamup.exception.ResourceNotFoundException;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectInvitationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectMessageRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.ProjectTaskRepository;
import com.teamup.repository.ProjectVacancyRepository;
import com.teamup.repository.SkillRepository;
import com.teamup.repository.TaskCommentRepository;
import com.teamup.repository.UserRepository;
import com.teamup.mapper.ProjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceMemberManagementTest {

    private static final Long OWNER_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long PROJECT_ID = 10L;

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private ProjectInvitationRepository projectInvitationRepository;
    @Mock
    private ProjectApplicationRepository projectApplicationRepository;
    @Mock
    private ProjectMessageRepository projectMessageRepository;
    @Mock
    private ProjectTaskRepository projectTaskRepository;
    @Mock
    private TaskCommentRepository taskCommentRepository;
    @Mock
    private ProjectVacancyRepository projectVacancyRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SkillRepository skillRepository;
    @Mock
    private ProjectMapper projectMapper;

    @InjectMocks
    private ProjectService service;

    @BeforeEach
    void authenticateAsOwner() {
        authenticateAs(OWNER_ID);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerCanRemoveMemberAndClosePreviousApplicationAndInvitation() {
        ProjectApplication application = ProjectApplication.builder()
                .projectId(PROJECT_ID)
                .userId(MEMBER_ID)
                .status(ApplicationStatus.ACCEPTED)
                .build();
        ProjectInvitation invitation = ProjectInvitation.builder()
                .projectId(PROJECT_ID)
                .userId(MEMBER_ID)
                .status(InvitationStatus.ACCEPTED)
                .build();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(projectApplicationRepository.findTopByProjectIdAndUserIdOrderByCreatedAtDesc(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(application));
        when(projectInvitationRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(invitation));

        service.removeMember(PROJECT_ID, MEMBER_ID);

        verify(projectMemberRepository).deleteByProjectIdAndUserId(PROJECT_ID, MEMBER_ID);
        verify(projectApplicationRepository).save(application);
        verify(projectInvitationRepository).save(invitation);
        assertEquals(ApplicationStatus.REMOVED, application.getStatus());
        assertEquals(InvitationStatus.REJECTED, invitation.getStatus());
    }

    @Test
    void nonOwnerCannotRemoveMember() {
        authenticateAs(MEMBER_ID);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        assertThrows(ForbiddenException.class, () -> service.removeMember(PROJECT_ID, MEMBER_ID));

        verifyNoInteractions(projectMemberRepository, projectApplicationRepository, projectInvitationRepository);
    }

    @Test
    void ownerCannotRemoveSelf() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        assertThrows(ForbiddenException.class, () -> service.removeMember(PROJECT_ID, OWNER_ID));

        verify(projectMemberRepository, never()).deleteByProjectIdAndUserId(PROJECT_ID, OWNER_ID);
        verifyNoInteractions(projectApplicationRepository, projectInvitationRepository);
    }

    @Test
    void ownerCanUpdateProject() {
        Project project = project();
        Skill java = Skill.builder().id(5L).name("Java").build();
        when(projectRepository.findByIdWithMembers(PROJECT_ID)).thenReturn(Optional.of(project));
        when(skillRepository.findAllById(Set.of(5L))).thenReturn(List.of(java));
        when(projectRepository.save(project)).thenReturn(project);
        when(projectMapper.toResponse(project)).thenReturn(
                ProjectResponse.builder().id(PROJECT_ID).title("Новое название").build()
        );

        CreateProjectRequest request = updateRequest("Новое название", "Новое описание", Set.of(5L));

        ProjectResponse response = service.updateProject(PROJECT_ID, request);

        assertEquals("Новое название", response.getTitle());
        assertEquals("Новое название", project.getTitle());
        assertEquals("Новое описание", project.getDescription());
        assertEquals(Set.of(java), project.getRequiredSkills());
        verify(projectRepository).save(project);
    }

    @Test
    void nonOwnerCannotUpdateProject() {
        authenticateAs(MEMBER_ID);
        when(projectRepository.findByIdWithMembers(PROJECT_ID)).thenReturn(Optional.of(project()));

        CreateProjectRequest request = updateRequest("Чужое название", "Чужое описание", Set.of());

        assertThrows(ForbiddenException.class, () -> service.updateProject(PROJECT_ID, request));

        verify(projectRepository, never()).save(org.mockito.ArgumentMatchers.any(Project.class));
        verifyNoInteractions(skillRepository);
    }

    @Test
    void deletingProjectRemovesTasksAndTheirComments() {
        Project project = project();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        service.deleteProject(PROJECT_ID);

        verify(projectApplicationRepository).deleteByProjectId(PROJECT_ID);
        verify(projectInvitationRepository).deleteByProjectId(PROJECT_ID);
        verify(projectMemberRepository).deleteByProjectId(PROJECT_ID);
        verify(projectMessageRepository).deleteByProjectId(PROJECT_ID);
        verify(taskCommentRepository).deleteByProjectId(PROJECT_ID);
        verify(projectTaskRepository).deleteByProjectId(PROJECT_ID);
        verify(projectVacancyRepository).deleteByProjectId(PROJECT_ID);
        verify(projectRepository).delete(project);
    }

    @Test
    void nonOwnerCannotDeleteProject() {
        authenticateAs(MEMBER_ID);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        assertThrows(ForbiddenException.class, () -> service.deleteProject(PROJECT_ID));

        verify(projectApplicationRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectInvitationRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectMemberRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectMessageRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(taskCommentRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectTaskRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectVacancyRepository, never()).deleteByProjectId(PROJECT_ID);
        verify(projectRepository, never()).delete(org.mockito.ArgumentMatchers.any(Project.class));
    }

    @Test
    void ownerCanOpenWorkspace() {
        when(projectRepository.findByIdWithMembers(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMapper.toResponse(org.mockito.ArgumentMatchers.any(Project.class)))
                .thenReturn(ProjectResponse.builder().id(PROJECT_ID).ownerId(OWNER_ID).build());

        ProjectResponse response = service.getWorkspaceProject(PROJECT_ID);

        assertEquals(PROJECT_ID, response.getId());
    }

    @Test
    void projectMemberCanOpenWorkspace() {
        authenticateAs(MEMBER_ID);
        when(projectRepository.findByIdWithMembers(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(true);
        when(projectMapper.toResponse(org.mockito.ArgumentMatchers.any(Project.class)))
                .thenReturn(ProjectResponse.builder().id(PROJECT_ID).ownerId(OWNER_ID).build());

        ProjectResponse response = service.getWorkspaceProject(PROJECT_ID);

        assertEquals(PROJECT_ID, response.getId());
    }

    @Test
    void unrelatedUserCannotOpenWorkspace() {
        authenticateAs(99L);
        when(projectRepository.findByIdWithMembers(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, 99L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.getWorkspaceProject(PROJECT_ID));
    }

    @Test
    void ownerCanUpdateMemberPosition() {

        ProjectMember member = member();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(member));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(memberUser()));

        UpdateMemberPositionRequest request = new UpdateMemberPositionRequest();
        request.setPosition("  Backend-разработчик  ");

        ProjectMemberResponse response = service.updateMemberPosition(PROJECT_ID, MEMBER_ID, request);

        assertEquals("Backend-разработчик", member.getPosition());
        assertEquals("Backend-разработчик", response.getPosition());
        assertEquals("MEMBER", response.getRole());
        verify(projectMemberRepository).save(member);
    }

    @Test
    void ownerCanClearMemberPosition() {

        ProjectMember member = member();
        member.setPosition("Frontend-разработчик");

        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(member));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(memberUser()));

        UpdateMemberPositionRequest request = new UpdateMemberPositionRequest();
        request.setPosition("   ");

        ProjectMemberResponse response = service.updateMemberPosition(PROJECT_ID, MEMBER_ID, request);

        assertNull(member.getPosition());
        assertNull(response.getPosition());
        verify(projectMemberRepository).save(member);
    }

    @Test
    void nonOwnerCannotUpdateMemberPosition() {

        authenticateAs(MEMBER_ID);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        UpdateMemberPositionRequest request = new UpdateMemberPositionRequest();
        request.setPosition("Backend-разработчик");

        assertThrows(
                ForbiddenException.class,
                () -> service.updateMemberPosition(PROJECT_ID, MEMBER_ID, request)
        );

        verifyNoInteractions(projectMemberRepository, userRepository);
    }

    @Test
    void unknownMemberPositionIsRejected() {

        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.empty());

        UpdateMemberPositionRequest request = new UpdateMemberPositionRequest();
        request.setPosition("Backend-разработчик");

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.updateMemberPosition(PROJECT_ID, MEMBER_ID, request)
        );

        verify(projectMemberRepository, never()).save(any(ProjectMember.class));
        verifyNoInteractions(userRepository);
    }

    @Test
    void tooLongPositionIsRejected() {

        ProjectMember member = member();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(member));

        UpdateMemberPositionRequest request = new UpdateMemberPositionRequest();
        request.setPosition("x".repeat(101));

        assertThrows(
                RuntimeException.class,
                () -> service.updateMemberPosition(PROJECT_ID, MEMBER_ID, request)
        );

        verify(projectMemberRepository, never()).save(any(ProjectMember.class));
        verifyNoInteractions(userRepository);
    }

    private static Project project() {
        return Project.builder()
                .id(PROJECT_ID)
                .owner(User.builder().id(OWNER_ID).build())
                .build();
    }

    private static ProjectMember member() {
        return ProjectMember.builder()
                .id(5L)
                .projectId(PROJECT_ID)
                .userId(MEMBER_ID)
                .role("MEMBER")
                .build();
    }

    private static User memberUser() {
        return User.builder()
                .id(MEMBER_ID)
                .firstName("Иван")
                .lastName("Иванов")
                .build();
    }

    private static CreateProjectRequest updateRequest(String title, String description, Set<Long> skillIds) {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setTitle(title);
        request.setDescription(description);
        request.setRequiredSkillIds(skillIds);
        return request;
    }

    private static void authenticateAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(userId, "test", List.of())
        );
    }
}