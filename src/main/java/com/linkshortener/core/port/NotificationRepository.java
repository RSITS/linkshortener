package com.linkshortener.core.port;

import com.linkshortener.core.model.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository {
    List<Notification> findByUser(UUID userUuid);
    void save(Notification notification);
    void saveAll(List<Notification> notifications);
}