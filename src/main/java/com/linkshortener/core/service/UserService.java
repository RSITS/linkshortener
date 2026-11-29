package com.linkshortener.core.service;

import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.model.User;
import com.linkshortener.core.model.UserState;
import com.linkshortener.core.port.UserRepository;

import java.util.List;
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
        UUID current = getCurrentUserUuid();
        return current != null ? current : createNewUser();
    }

    public UUID getCurrentUserUuid() {
        return userRepository.load().getCurrentUserUuid();
    }

    public UUID createNewUser() {
        UserState state = userRepository.load();
        UUID uuid = UUID.randomUUID();
        state.addUser(new User(uuid, nowMillis.getAsLong()));
        state.setCurrentUserUuid(uuid);
        userRepository.save(state);
        return uuid;
    }

    public void switchUser(UUID uuid) {
        UserState state = userRepository.load();
        if (state.findUser(uuid).isEmpty()) {
            throw new ValidationException("Пользователь " + uuid + " не найден");
        }
        state.setCurrentUserUuid(uuid);
        userRepository.save(state);
    }

    public List<User> listUsers() {
        return userRepository.load().getUsers();
    }
}