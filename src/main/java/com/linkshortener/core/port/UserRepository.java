package com.linkshortener.core.port;

import com.linkshortener.core.model.UserState;

public interface UserRepository {
    UserState load();
    void save(UserState state);
}