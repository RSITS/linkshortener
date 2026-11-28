package com.linkshortener.core.model;

import java.util.Objects;
import java.util.UUID;

public class User {

    private final UUID uuid;
    private final long createdAtMillis;

    public User(UUID uuid, long createdAtMillis) {
        this.uuid = Objects.requireNonNull(uuid, "uuid не может быть null");
        this.createdAtMillis = createdAtMillis;
    }

    public UUID getUuid() { return uuid; }
    public long getCreatedAtMillis() { return createdAtMillis; }
}