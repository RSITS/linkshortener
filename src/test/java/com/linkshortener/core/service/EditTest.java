package com.linkshortener.core.service;

import com.linkshortener.core.exception.AccessDeniedException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.generator.ShortCodeGenerator;
import com.linkshortener.core.model.LinkStatus;
import com.linkshortener.core.model.NotificationType;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.BrowserOpener;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditTest {

    private static final long START = 1_000L;

    private final AtomicLong now = new AtomicLong(START);
    private final MemoryLinkRepository links = new MemoryLinkRepository();
    private final MemoryUserRepository users = new MemoryUserRepository();
    private final MemoryNotificationRepository notifications = new MemoryNotificationRepository();
    private final UserService userService = new UserService(users, now::get);
    private final NotificationService notificationService = new NotificationService(notifications, now::get);
    private final LinkSettings settings = new LinkSettings(60, 0, 2048);
    private final ShortCodeGenerator fakeGenerator = (url, uuid, time, nonce) -> "code" + nonce;
    private final BrowserOpener browser = url -> true;
    private final LinkService service = new LinkService(
            links, userService, fakeGenerator, settings, now::get, browser, notificationService);

    @Test
    void editLowerLimitBlocksAndNotifies() {
        ShortLink link = service.create("https://example.com", 0); // безлимит
        service.go(link.getCode());
        service.go(link.getCode());

        ShortLink edited = service.editMaxClicks(link.getCode(), 1);

        assertEquals(LinkStatus.LIMIT_REACHED, edited.getStatus());
        assertEquals(1, notifications.findByUser(link.getOwnerUuid()).size());
        assertEquals(NotificationType.LIMIT_REACHED, notifications.findByUser(link.getOwnerUuid()).get(0).getType());
        assertThrows(LinkUnavailableException.class, () -> service.go(link.getCode()));
    }

    @Test
    void editRaiseLimitUnblocks() {
        ShortLink link = service.create("https://example.com", 1);
        service.go(link.getCode());
        assertEquals(LinkStatus.LIMIT_REACHED, links.findByCode(link.getCode()).orElseThrow().getStatus());

        ShortLink edited = service.editMaxClicks(link.getCode(), 5);

        assertEquals(LinkStatus.ACTIVE, edited.getStatus());
        RedirectResult result = service.go(link.getCode());
        assertTrue(result.browserOpened());
        assertEquals(2, links.findByCode(link.getCode()).orElseThrow().getClickCount());
    }

    @Test
    void editToUnlimitedUnblocks() {
        ShortLink link = service.create("https://example.com", 1);
        service.go(link.getCode());

        ShortLink edited = service.editMaxClicks(link.getCode(), 0);

        assertEquals(LinkStatus.ACTIVE, edited.getStatus());
        assertEquals(0, edited.getMaxClicks());
        service.go(link.getCode());
        assertEquals(2, links.findByCode(link.getCode()).orElseThrow().getClickCount());
    }

    @Test
    void editRejectsNegativeLimit() {
        ShortLink link = service.create("https://example.com", null);
        assertThrows(ValidationException.class, () -> service.editMaxClicks(link.getCode(), -1));
    }

    @Test
    void editForeignLinkDenied() {
        ShortLink link = service.create("https://example.com", null);
        userService.createNewUser();
        assertThrows(AccessDeniedException.class, () -> service.editMaxClicks(link.getCode(), 5));
        assertEquals(0, links.findByCode(link.getCode()).orElseThrow().getMaxClicks()); // не изменён
    }

    @Test
    void editExpiredLinkRejectedAndCleaned() {
        ShortLink link = service.create("https://example.com", null);
        now.set(START + 60_000L); // TTL истёк

        assertThrows(LinkUnavailableException.class, () -> service.editMaxClicks(link.getCode(), 5));
        assertTrue(links.findByCode(link.getCode()).isEmpty());
    }

    @Test
    void editSameLimitDoesNotDuplicateNotification() {
        ShortLink link = service.create("https://example.com", 1);
        service.go(link.getCode()); // блокировка + 1 уведомление
        assertEquals(1, notifications.findByUser(link.getOwnerUuid()).size());

        service.editMaxClicks(link.getCode(), 1);

        assertEquals(1, notifications.findByUser(link.getOwnerUuid()).size());
    }
}