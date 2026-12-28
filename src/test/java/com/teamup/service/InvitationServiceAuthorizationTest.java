package com.teamup.service;

import com.teamup.entity.Project;
import com.teamup.entity.ProjectApplication;
import com.teamup.entity.ProjectInvitation;
import com.teamup.entity.User;
import com.teamup.enums.ApplicationStatus;
import com.teamup.enums.InvitationStatus;
import com.teamup.repository.ProjectApplicationRepository;
import com.teamup.repository.ProjectInvitationRepository;
import com.teamup.repository.ProjectMemberRepository;
import com.teamup.repository.ProjectRepository;
import com.teamup.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvitationServiceAuthorizationTest {

    private static final Long OWNER_ID = 1L;
    private static final Long INVITED_USER_ID = 2L;
    private static final Long OTHER_USER_ID = 3L;
    private static final Long PROJECT_ID = 10L;
    private static final Long INVITATION_ID = 30L;

    @Mock
    private ProjectInvitationRepository invitationRepository;
    @Mock
    private ProjectApplicationRepository applicationRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository memberRepository;
    @Mock
    private ProjectMemberService memberService;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InvitationService service;

    @BeforeEach
    void authenticateAsOtherUser() {
        authenticateAs(OTHER_USER_ID);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void nonOwnerCannotInviteUserToProject() {
        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(Project.builder()
                        .id(PROJECT_ID)
                        .owner(User.builder().id(OWNER_ID).build())
                        .build()));

        assertThrows(AccessDeniedException.class,
                () -> service.invite(PROJECT_ID, INVITED_USER_ID));

        verifyNoInteractions(invitationRepository, memberRepository, userRepository);
    }

    @Test
    void userCannotAcceptInvitationAddressedToSomeoneElse() {
        when(invitationRepository.findById(INVITATION_ID))
                .thenReturn(Optional.of(invitation(INVITED_USER_ID)));

        assertThrows(AccessDeniedException.class, () -> service.accept(INVITATION_ID));

        verify(invitationRepository, never()).save(
                org.mockito.ArgumentMatchers.any(ProjectInvitation.class));
        verifyNoInteractions(memberRepository, projectRepository, userRepository);
    }

    @Test
    void userCannotRejectInvitationAddressedToSomeoneElse() {
        when(invitationRepository.findById(INVITATION_ID))
                .thenReturn(Optional.of(invitation(INVITED_USER_ID)));

        assertThrows(AccessDeniedException.class, () -> service.reject(INVITATION_ID));

        verify(invitationRepository, never()).save(
                org.mockito.ArgumentMatchers.any(ProjectInvitation.class));
        verifyNoInteractions(memberRepository, projectRepository, userRepository);
    }

    @Test
    void userCannotReadAnotherUsersInvitations() {
        assertThrows(AccessDeniedException.class,
                () -> service.getMyInvitations(INVITED_USER_ID));

        verifyNoInteractions(invitationRepository);
    }

    @Test
    void invitationStatusesAreScopedToProjectsOwnedByCurrentUser() {
        authenticateAs(OWNER_ID);
        Project memberProject = Project.builder().id(10L).build();
        Project invitedProject = Project.builder().id(11L).build();
        Project emptyProject = Project.builder().id(12L).build();

        when(projectRepository.findByOwnerIdWithMembers(OWNER_ID))
                .thenReturn(List.of(memberProject, invitedProject, emptyProject));
        when(memberRepository.existsByProjectIdAndUserId(10L, INVITED_USER_ID)).thenReturn(true);
        when(memberRepository.existsByProjectIdAndUserId(11L, INVITED_USER_ID)).thenReturn(false);
        when(memberRepository.existsByProjectIdAndUserId(12L, INVITED_USER_ID)).thenReturn(false);
        when(invitationRepository.findByProjectIdAndUserId(11L, INVITED_USER_ID))
                .thenReturn(Optional.of(ProjectInvitation.builder()
                        .id(INVITATION_ID)
                        .projectId(11L)
                        .userId(INVITED_USER_ID)
                        .status(InvitationStatus.PENDING)
                        .build()));
        when(invitationRepository.findByProjectIdAndUserId(12L, INVITED_USER_ID))
                .thenReturn(Optional.empty());

        List<String> statuses = service.getInvitationStatuses(INVITED_USER_ID);

        assertEquals(List.of("10:MEMBER", "11:PENDING", "12:NONE"), statuses);
        verify(projectRepository).findByOwnerIdWithMembers(OWNER_ID);
        verify(projectRepository, never()).findByOwnerIdWithMembers(INVITED_USER_ID);
        verify(projectRepository, never()).findByOwnerIdWithMembers(OTHER_USER_ID);
        verify(invitationRepository, never()).findByProjectIdAndUserId(10L, INVITED_USER_ID);
    }

    @Test
    void invitationStatusesDoNotQueryInvitationsWithoutOwnedProjects() {
        authenticateAs(OWNER_ID);
        when(projectRepository.findByOwnerIdWithMembers(OWNER_ID)).thenReturn(List.of());

        List<String> statuses = service.getInvitationStatuses(INVITED_USER_ID);

        assertEquals(List.of(), statuses);
        verify(projectRepository).findByOwnerIdWithMembers(OWNER_ID);
        verifyNoInteractions(invitationRepository, memberRepository);
    }

    @Test
    void acceptingInvitationAddsMemberAndClosesPendingApplication() {
        authenticateAs(INVITED_USER_ID);
        ProjectInvitation invitation = invitation(INVITED_USER_ID);
        ProjectApplication application = ProjectApplication.builder()
                .projectId(PROJECT_ID)
                .userId(INVITED_USER_ID)
                .status(ApplicationStatus.PENDING)
                .build();
        when(invitationRepository.findById(INVITATION_ID)).thenReturn(Optional.of(invitation));
        when(memberRepository.existsByProjectIdAndUserId(PROJECT_ID, INVITED_USER_ID)).thenReturn(false);
        when(applicationRepository.findTopByProjectIdAndUserIdOrderByCreatedAtDesc(PROJECT_ID, INVITED_USER_ID))
                .thenReturn(Optional.of(application));
        stubProjectOwner();

        service.accept(INVITATION_ID);

        verify(memberService).addMember(PROJECT_ID, INVITED_USER_ID);
        assertEquals(InvitationStatus.ACCEPTED, invitation.getStatus());
        assertEquals(ApplicationStatus.ACCEPTED, application.getStatus());
    }

    @Test
    void acceptingInvitationDoesNotCreateDuplicateMembership() {
        authenticateAs(INVITED_USER_ID);
        ProjectInvitation invitation = invitation(INVITED_USER_ID);
        when(invitationRepository.findById(INVITATION_ID)).thenReturn(Optional.of(invitation));
        when(memberRepository.existsByProjectIdAndUserId(PROJECT_ID, INVITED_USER_ID)).thenReturn(true);
        when(applicationRepository.findTopByProjectIdAndUserIdOrderByCreatedAtDesc(PROJECT_ID, INVITED_USER_ID))
                .thenReturn(Optional.empty());
        stubProjectOwner();

        service.accept(INVITATION_ID);

        verify(memberService, never()).addMember(PROJECT_ID, INVITED_USER_ID);
        assertEquals(InvitationStatus.ACCEPTED, invitation.getStatus());
    }

    private void stubProjectOwner() {
        when(projectRepository.findById(PROJECT_ID))
                .thenReturn(Optional.of(Project.builder()
                        .id(PROJECT_ID)
                        .title("Test project")
                        .owner(User.builder()
                                .id(OWNER_ID)
                                .firstName("Owner")
                                .lastName("User")
                                .build())
                        .build()));
        when(userRepository.findById(OWNER_ID))
                .thenReturn(Optional.of(User.builder()
                        .id(OWNER_ID)
                        .firstName("Owner")
                        .lastName("User")
                        .build()));
    }

    private static ProjectInvitation invitation(Long invitedUserId) {
        return ProjectInvitation.builder()
                .id(INVITATION_ID)
                .projectId(PROJECT_ID)
                .userId(invitedUserId)
                .status(InvitationStatus.PENDING)
                .build();
    }

    private static void authenticateAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(userId, "test",
                        List.of())
        );
    }
}
