package com.teamup.service;

import com.teamup.enums.NotificationType;
import com.teamup.repository.UserNotificationRepository;
import com.teamup.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private static final Long USER_ID = 24L;

    private UserNotificationRepository notificationRepository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(UserNotificationRepository.class);
        service = new NotificationService(notificationRepository, mock(UserRepository.class));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(USER_ID, "test", List.of())
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void notificationFeedExcludesDirectMessageNotifications() {
        when(notificationRepository.findTop100ByRecipientIdAndTypeNotOrderByCreatedAtDesc(
                USER_ID,
                NotificationType.NEW_MESSAGE
        )).thenReturn(List.of());

        assertEquals(0, service.getMine().size());
        verify(notificationRepository).findTop100ByRecipientIdAndTypeNotOrderByCreatedAtDesc(
                USER_ID,
                NotificationType.NEW_MESSAGE
        );
    }

    @Test
    void unreadNotificationCountExcludesDirectMessages() {
        when(notificationRepository.countByRecipientIdAndReadAtIsNullAndTypeNot(
                USER_ID,
                NotificationType.NEW_MESSAGE
        )).thenReturn(2L);

        assertEquals(2L, service.getUnreadCount());
    }

    @Test
    void deleteRemovesOnlyCurrentUsersNotification() {
        service.delete(10L);

        verify(notificationRepository).deleteByIdAndRecipientId(10L, USER_ID);
    }

    @Test
    void deleteSelectedNormalizesIdsAndIgnoresEmptySelection() {
        service.deleteSelected(null);
        service.deleteSelected(List.of());
        service.deleteSelected(Arrays.asList(null, null));

        verifyNoInteractions(notificationRepository);

        service.deleteSelected(Arrays.asList(3L, null, 3L, 4L));

        verify(notificationRepository).deleteByIdInAndRecipientId(List.of(3L, 4L), USER_ID);
    }

    @Test
    void deleteAllClearsOnlyCurrentUsersNotifications() {
        service.deleteAll();

        verify(notificationRepository).deleteAllByRecipientId(USER_ID);
    }
}
