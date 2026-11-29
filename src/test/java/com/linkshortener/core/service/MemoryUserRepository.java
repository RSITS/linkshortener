package com.linkshortener.core.service;

import com.linkshortener.core.model.UserState;
import com.linkshortener.core.port.UserRepository;

public final class MemoryUserRepository implements UserRepository {

    private UserState state = new UserState();

    @Override
    public UserState load() {
        return state;
    }

    @Override
    public void save(UserState state) {
        this.state = state;
    }
}