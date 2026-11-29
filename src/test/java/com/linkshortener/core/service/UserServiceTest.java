package com.linkshortener.core.service;

import com.linkshortener.core.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void createNewUserSwitchesCurrent() {
        MemoryUserRepository repo = new MemoryUserRepository();
        UserService service = new UserService(repo, () -> 1000L);

        UUID first = service.ensureCurrentUser();
        UUID second = service.createNewUser();

        assertNotEquals(first, second);
        assertEquals(second, service.getCurrentUserUuid());
        assertEquals(2, repo.load().getUsers().size());
    }

    @Test
    void switchUserChangesCurrent() {
        MemoryUserRepository repo = new MemoryUserRepository();
        UserService service = new UserService(repo, () -> 1000L);

        UUID first = service.ensureCurrentUser();
        service.createNewUser();
        service.switchUser(first);

        assertEquals(first, service.getCurrentUserUuid());
        assertEquals(2, repo.load().getUsers().size());
    }

    @Test
    void switchToUnknownUserThrows() {
        MemoryUserRepository repo = new MemoryUserRepository();
        UserService service = new UserService(repo, () -> 1000L);
        service.ensureCurrentUser();

        assertThrows(ValidationException.class, () -> service.switchUser(UUID.randomUUID()));
    }
}