package com.linkshortener.core.service;

import com.linkshortener.core.model.User;
import com.linkshortener.core.model.UserState;
import com.linkshortener.core.port.UserRepository;

import java.util.UUID;
import java.util.function.LongSupplier;

public class UserService {

    private final UserRepository userRepository;
    private final LongSupplier nowMillis;

    public UserService(UserRepository userRepository, LongSupplier nowMillis) {
        this.userRepository = userRepository;
        this.nowMillis = nowMillis;
    }

    public UUID ensureCurrentUser() {
        UserState state = userRepository.load();
        UUID current = state.getCurrentUserUuid();
        if (current != null) {
            return current;
        }
        UUID uuid = UUID.randomUUID();
        state.addUser(new User(uuid, nowMillis.getAsLong()));
        state.setCurrentUserUuid(uuid);
        userRepository.save(state);
        return uuid;
    }

    public UUID getCurrentUserUuid() {
        return userRepository.load().getCurrentUserUuid();
    }
}