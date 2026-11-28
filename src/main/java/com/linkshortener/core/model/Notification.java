package com.linkshortener.core.model;

import java.util.Objects;
import java.util.UUID;

public class Notification {

    private final UUID id;
    private final UUID userUuid;      // кому
    private final String linkCode;    // о какой ссылке
    private final NotificationType type;
    private final String message;
    private final long createdAtMillis;
    private boolean read;

    public Notification(UUID userUuid, String linkCode, NotificationType type,
                        String message, long createdAtMillis) {
        this.id = UUID.randomUUID();
        this.userUuid = Objects.requireNonNull(userUuid, "userUuid не может быть null");
        this.linkCode = Objects.requireNonNull(linkCode, "linkCode не может быть null");
        this.type = Objects.requireNonNull(type, "type не может быть null");
        this.message = Objects.requireNonNull(message, "message не может быть null");
        this.createdAtMillis = createdAtMillis;
        this.read = false;
    }

    public void markRead() { this.read = true; }

    public UUID getId() { return id; }
    public UUID getUserUuid() { return userUuid; }
    public String getLinkCode() { return linkCode; }
    public NotificationType getType() { return type; }
    public String getMessage() { return message; }
    public long getCreatedAtMillis() { return createdAtMillis; }
    public boolean isRead() { return read; }
}