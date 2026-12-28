package com.teamup.service;

import com.teamup.dto.response.NotificationResponse;
import com.teamup.dto.response.UserShortResponse;
import com.teamup.entity.User;
import com.teamup.entity.UserNotification;
import com.teamup.enums.NotificationType;
import com.teamup.repository.UserNotificationRepository;
import com.teamup.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final UserNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public void create(Long recipientId, Long actorId, NotificationType type, String title, String body, String targetUrl) {
        if (recipientId.equals(actorId)) {
            return;
        }
        notificationRepository.save(UserNotification.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .type(type)
                .title(title)
                .body(body)
                .targetUrl(targetUrl)
                .build());
    }

    public List<NotificationResponse> getMine() {
        Long userId = currentUserId();
        return notificationRepository.findTop100ByRecipientIdAndTypeNotOrderByCreatedAtDesc(
                userId,
                NotificationType.NEW_MESSAGE
            )
                .stream().map(this::toResponse).toList();
    }

    public long getUnreadCount() {
        return notificationRepository.countByRecipientIdAndReadAtIsNullAndTypeNot(
            currentUserId(),
            NotificationType.NEW_MESSAGE
        );
    }

    @Transactional
    public void markRead(Long id) {
        notificationRepository.markRead(id, currentUserId());
    }

    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(currentUserId());
    }

    @Transactional
    public void delete(Long id) {
        notificationRepository.deleteByIdAndRecipientId(id, currentUserId());
    }

    @Transactional
    public void deleteSelected(List<Long> ids) {
        if (ids == null) {
            return;
        }
        List<Long> normalizedIds = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        notificationRepository.deleteByIdInAndRecipientId(normalizedIds, currentUserId());
    }

    @Transactional
    public void deleteAll() {
        notificationRepository.deleteAllByRecipientId(currentUserId());
    }

    private NotificationResponse toResponse(UserNotification notification) {
        UserShortResponse actor = null;
        if (notification.getActorId() != null) {
            actor = userRepository.findById(notification.getActorId())
                    .map(user -> UserShortResponse.builder()
                            .id(user.getId())
                            .firstName(user.getFirstName())
                            .lastName(user.getLastName())
                            .avatarUrl(user.getAvatarUrl())
                            .build())
                    .orElse(null);
        }
        return NotificationResponse.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .body(notification.getBody())
                .targetUrl(notification.getTargetUrl())
                .actor(actor)
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .build();
    }

    private Long currentUserId() {
        return (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}