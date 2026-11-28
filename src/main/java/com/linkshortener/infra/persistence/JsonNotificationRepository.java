package com.linkshortener.infra.persistence;

import com.linkshortener.core.model.Notification;
import com.linkshortener.core.port.NotificationRepository;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class JsonNotificationRepository implements NotificationRepository {

    private final JsonFileStore store;
    private final Map<UUID, Notification> byId = new LinkedHashMap<>();

    public JsonNotificationRepository(Path file) {
        this.store = new JsonFileStore(file);
        Notification[] loaded = store.read(Notification[].class);
        if (loaded != null) {
            for (Notification n : loaded) {
                byId.put(n.getId(), n);
            }
        }
    }

    @Override
    public synchronized List<Notification> findByUser(UUID userUuid) {
        return byId.values().stream()
                .filter(n -> n.getUserUuid().equals(userUuid))
                .toList();
    }

    @Override
    public synchronized void save(Notification notification) {
        byId.put(notification.getId(), notification);
        store.write(byId.values());
    }

    @Override
    public synchronized void saveAll(List<Notification> notifications) {
        for (Notification n : notifications) {
            byId.put(n.getId(), n);
        }
        store.write(byId.values());
    }
}