package com.company.hcm.notifications.service;

import com.company.hcm.notifications.entity.Notification;
import com.company.hcm.notifications.repository.NotificationRepository;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void notifyUser(String userId, String title, String message, String type, String link) {
        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .type(type)
                .link(link)
                .isRead(false)
                .build();
        notificationRepository.save(notification);
    }

    @Transactional
    public void broadcast(String title, String message, String type, String link) {
        notifyUser(null, title, message, type, link);
    }

    @Transactional(readOnly = true)
    public List<Notification> listForUser(UserPrincipal principal) {
        return notificationRepository.findVisibleToUser(principal.getId());
    }

    @Transactional
    public void markAsRead(String id, UserPrincipal principal) {
        notificationRepository.findById(id).ifPresent(n -> {
            if (n.getUserId() == null || n.getUserId().equals(principal.getId())) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Transactional
    public void markAllAsRead(UserPrincipal principal) {
        notificationRepository.markAllVisibleRead(principal.getId());
    }
}
