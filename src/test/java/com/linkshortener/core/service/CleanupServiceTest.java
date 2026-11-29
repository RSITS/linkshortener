package com.linkshortener.core.service;

import com.linkshortener.core.model.NotificationType;
import com.linkshortener.core.model.ShortLink;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CleanupServiceTest {

    private static final long NOW = 1_000L;

    private final AtomicLong now = new AtomicLong(NOW);
    private final MemoryLinkRepository links = new MemoryLinkRepository();
    private final MemoryNotificationRepository notifications = new MemoryNotificationRepository();
    private final NotificationService notificationService = new NotificationService(notifications, now::get);
    private final CleanupService cleanup = new CleanupService(links, notificationService, now::get);
    private final UUID owner = UUID.randomUUID();

    @Test
    void removesExpiredLinkAndNotifiesOwner() {
        links.save(new ShortLink("exp", "https://a.example", owner, 0L, 500L, 0));

        int removed = cleanup.cleanupExpired();

        assertEquals(1, removed);
        assertTrue(links.findByCode("exp").isEmpty());
        assertEquals(1, notifications.findByUser(owner).size());
        assertEquals(NotificationType.EXPIRED, notifications.findByUser(owner).get(0).getType());
    }

    @Test
    void keepsActiveLink() {
        links.save(new ShortLink("act", "https://b.example", owner, 0L, 5_000L, 0));

        int removed = cleanup.cleanupExpired();

        assertEquals(0, removed);
        assertTrue(links.findByCode("act").isPresent());
        assertTrue(notifications.findByUser(owner).isEmpty());
    }

    @Test
    void removesOnlyExpiredAmongMany() {
        links.save(new ShortLink("exp1", "https://a.example", owner, 0L, 500L, 0));
        links.save(new ShortLink("exp2", "https://b.example", owner, 0L, 999L, 0));
        links.save(new ShortLink("act", "https://c.example", owner, 0L, 5_000L, 0));

        int removed = cleanup.cleanupExpired();

        assertEquals(2, removed);
        assertEquals(1, links.findAll().size());
        assertTrue(links.findByCode("act").isPresent());
        assertEquals(2, notifications.findByUser(owner).size());
    }

    @Test
    void notifiesEachOwnerSeparately() {
        UUID other = UUID.randomUUID();
        links.save(new ShortLink("e1", "https://a.example", owner, 0L, 500L, 0));
        links.save(new ShortLink("e2", "https://b.example", other, 0L, 500L, 0));

        cleanup.cleanupExpired();

        assertEquals(1, notifications.findByUser(owner).size());
        assertEquals(1, notifications.findByUser(other).size());
    }
}