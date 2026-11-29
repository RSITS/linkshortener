package com.linkshortener.core.service;

import com.linkshortener.core.model.Notification;
import com.linkshortener.core.model.NotificationType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceTest {

    private final MemoryNotificationRepository repo = new MemoryNotificationRepository();
    private final NotificationService service = new NotificationService(repo, () -> 1000L);
    private final UUID owner = UUID.randomUUID();

    @Test
    void notifyLimitReachedCreatesUnreadNotification() {
        service.notifyLimitReached(owner, "abc123");

        List<Notification> list = service.findByUser(owner);
        assertEquals(1, list.size());
        Notification n = list.get(0);
        assertEquals(NotificationType.LIMIT_REACHED, n.getType());
        assertEquals("abc123", n.getLinkCode());
        assertFalse(n.isRead());
        assertEquals(1000L, n.getCreatedAtMillis());
    }

    @Test
    void notifyExpiredCreatesNotification() {
        service.notifyExpired(owner, "abc123");
        assertEquals(NotificationType.EXPIRED, service.findByUser(owner).get(0).getType());
    }

    @Test
    void markAllReadMarksOnlyOwnNotifications() {
        UUID other = UUID.randomUUID();
        service.notifyLimitReached(owner, "a");
        service.notifyExpired(other, "b");

        service.markAllRead(owner);

        assertTrue(service.findUnread(owner).isEmpty());
        assertEquals(1, service.findUnread(other).size());
    }
}