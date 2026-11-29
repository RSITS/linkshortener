package com.linkshortener.core.service;

import com.linkshortener.core.model.Notification;
import com.linkshortener.core.model.NotificationType;
import com.linkshortener.core.port.NotificationRepository;

import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;

public class NotificationService {

    private final NotificationRepository repository;
    private final LongSupplier nowMillis;

    public NotificationService(NotificationRepository repository, LongSupplier nowMillis) {
        this.repository = repository;
        this.nowMillis = nowMillis;
    }

    public void notifyLimitReached(UUID owner, String linkCode) {
        repository.save(new Notification(owner, linkCode, NotificationType.LIMIT_REACHED,
                "Лимит переходов по ссылке " + linkCode + " исчерпан. Создайте новую ссылку.",
                nowMillis.getAsLong()));
    }

    public void notifyExpired(UUID owner, String linkCode) {
        repository.save(new Notification(owner, linkCode, NotificationType.EXPIRED,
                "Срок действия ссылки " + linkCode + " истёк. Создайте новую ссылку.",
                nowMillis.getAsLong()));
    }

    public List<Notification> findByUser(UUID user) {
        return repository.findByUser(user);
    }

    public List<Notification> findUnread(UUID user) {
        return repository.findByUser(user).stream()
                .filter(n -> !n.isRead())
                .toList();
    }

    public void markAllRead(UUID user) {
        List<Notification> unread = findUnread(user);
        unread.forEach(Notification::markRead);
        repository.saveAll(unread);
    }
}