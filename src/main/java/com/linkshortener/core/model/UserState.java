package com.linkshortener.core.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserState {

    private UUID currentUserUuid;              // null — до первого create
    private final List<User> users = new ArrayList<>();

    public UUID getCurrentUserUuid() {
        return currentUserUuid;
    }

    public void setCurrentUserUuid(UUID currentUserUuid) {
        this.currentUserUuid = currentUserUuid;
    }

    public List<User> getUsers() {
        return List.copyOf(users);
    }

    public void addUser(User user) {
        users.add(user);
    }

    public Optional<User> findUser(UUID uuid) {
        return users.stream()
                .filter(u -> u.getUuid().equals(uuid))
                .findFirst();
    }
}