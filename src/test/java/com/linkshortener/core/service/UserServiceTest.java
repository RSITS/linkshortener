package com.linkshortener.core.service;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UserServiceTest {

    @Test
    void firstCallCreatesUserAndPersists() {
        MemoryUserRepository repo = new MemoryUserRepository();
        UserService service = new UserService(repo, () -> 1000L);

        UUID uuid = service.ensureCurrentUser();

        assertNotNull(uuid);
        assertEquals(uuid, repo.load().getCurrentUserUuid());
        assertEquals(1, repo.load().getUsers().size());
        assertEquals(1000L, repo.load().getUsers().get(0).getCreatedAtMillis());
    }

    @Test
    void secondCallReusesSameUser() {
        MemoryUserRepository repo = new MemoryUserRepository();
        UserService service = new UserService(repo, () -> 1000L);

        UUID first = service.ensureCurrentUser();
        UUID second = service.ensureCurrentUser();

        assertEquals(first, second);
        assertEquals(1, repo.load().getUsers().size());
    }
}