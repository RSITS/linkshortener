package com.linkshortener.core.service;

import com.linkshortener.core.model.Notification;
import com.linkshortener.core.port.NotificationRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MemoryNotificationRepository implements NotificationRepository {

    private final Map<UUID, Notification> byId = new HashMap<>();

    @Override
    public List<Notification> findByUser(UUID userUuid) {
        return byId.values().stream()
                .filter(n -> n.getUserUuid().equals(userUuid))
                .toList();
    }

    @Override
    public void save(Notification notification) {
        byId.put(notification.getId(), notification);
    }

    @Override
    public void saveAll(List<Notification> notifications) {
        for (Notification n : notifications) {
            byId.put(n.getId(), n);
        }
    }
}