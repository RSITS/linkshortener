package com.linkshortener.infra.persistence;

import com.linkshortener.core.model.UserState;
import com.linkshortener.core.port.UserRepository;

import java.nio.file.Path;

public final class JsonUserRepository implements UserRepository {

    private final JsonFileStore store;
    private UserState state;

    public JsonUserRepository(Path file) {
        this.store = new JsonFileStore(file);
        UserState loaded = store.read(UserState.class);
        this.state = loaded != null ? loaded : new UserState();
    }

    @Override
    public synchronized UserState load() {
        return state;
    }

    @Override
    public synchronized void save(UserState state) {
        this.state = state;
        store.write(state);
    }
}