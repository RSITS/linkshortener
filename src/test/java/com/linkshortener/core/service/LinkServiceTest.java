package com.linkshortener.core.service;

import com.linkshortener.core.exception.AccessDeniedException;
import com.linkshortener.core.exception.LinkNotFoundException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.generator.HashCodeGenerator;
import com.linkshortener.core.generator.ShortCodeGenerator;
import com.linkshortener.core.model.NotificationType;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.BrowserOpener;
import com.linkshortener.core.port.LinkRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkServiceTest {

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
    void createSavesLinkWithTtlAndDefaultLimit() {
        ShortLink link = service.create("https://example.com", null);

        assertEquals("code0", link.getCode());
        assertEquals(START, link.getCreatedAtMillis());
        assertEquals(START + 60_000L, link.getExpiresAtMillis());
        assertEquals(0, link.getMaxClicks());
        assertNotNull(link.getOwnerUuid());
        assertTrue(links.findByCode("code0").isPresent());
    }

    @Test
    void createUsesExplicitMaxClicks() {
        assertEquals(5, service.create("https://example.com", 5).getMaxClicks());
    }

    @Test
    void createRejectsNegativeMaxClicks() {
        assertThrows(ValidationException.class, () -> service.create("https://example.com", -1));
        assertTrue(links.findAll().isEmpty());
    }

    @Test
    void createRejectsInvalidUrl() {
        assertThrows(ValidationException.class, () -> service.create("not a url", null));
        assertTrue(links.findAll().isEmpty());
    }

    @Test
    void createRetriesWhenCodeIsTaken() {
        ShortCodeGenerator collisionGenerator = (url, uuid, time, nonce) -> nonce == 0 ? "AAAAAA" : "BBBBBB";
        LinkService svc = new LinkService(links, userService, collisionGenerator, settings, now::get, browser, notificationService);
        links.save(new ShortLink("AAAAAA", "https://other.example", UUID.randomUUID(), START, START + 60_000L, 0));

        ShortLink created = svc.create("https://example.com", null);

        assertEquals("BBBBBB", created.getCode());
        assertEquals(2, links.findAll().size());
    }

    @Test
    void differentUsersGetDifferentCodesForSameUrl() {
        LinkRepository sharedLinks = new MemoryLinkRepository();
        LinkService first = new LinkService(sharedLinks,
                new UserService(new MemoryUserRepository(), now::get),
                new HashCodeGenerator(6), settings, now::get, browser, notificationService);
        LinkService second = new LinkService(sharedLinks,
                new UserService(new MemoryUserRepository(), now::get),
                new HashCodeGenerator(6), settings, now::get, browser, notificationService);

        String code1 = first.create("https://example.com", null).getCode();
        String code2 = second.create("https://example.com", null).getCode();

        assertNotEquals(code1, code2);
    }

    @Test
    void goOpensBrowserAndCountsClick() {
        ShortLink link = service.create("https://example.com", null);

        RedirectResult result = service.go(link.getCode());

        assertEquals("https://example.com", result.originalUrl());
        assertTrue(result.browserOpened());
        assertEquals(1, links.findByCode(link.getCode()).orElseThrow().getClickCount());
    }

    @Test
    void goBlocksAfterLimitIsReached() {
        ShortLink link = service.create("https://example.com", 2);
        UUID owner = link.getOwnerUuid();

        service.go(link.getCode());
        RedirectResult second = service.go(link.getCode());
        assertTrue(second.limitJustReached());
        assertEquals(1, notifications.findByUser(owner).size());
        assertEquals(NotificationType.LIMIT_REACHED, notifications.findByUser(owner).get(0).getType());

        assertThrows(LinkUnavailableException.class, () -> service.go(link.getCode()));
        assertEquals(2, links.findByCode(link.getCode()).orElseThrow().getClickCount());
        assertEquals(1, notifications.findByUser(owner).size());
    }

    @Test
    void goOnUnknownCodeThrows() {
        assertThrows(LinkNotFoundException.class, () -> service.go("nope"));
    }

    @Test
    void goOnExpiredLinkDeletesItAndNotifies() {
        ShortLink link = service.create("https://example.com", null);
        UUID owner = link.getOwnerUuid();
        now.set(START + 60_000L);

        assertThrows(LinkUnavailableException.class, () -> service.go(link.getCode()));

        assertTrue(links.findAll().isEmpty());
        assertEquals(1, notifications.findByUser(owner).size());
        assertEquals(NotificationType.EXPIRED, notifications.findByUser(owner).get(0).getType());
    }

    @Test
    void goCountsClickEvenWhenBrowserUnavailable() {
        BrowserOpener noBrowser = url -> false;
        LinkService svc = new LinkService(links, userService, fakeGenerator, settings, now::get, noBrowser, notificationService);
        ShortLink link = svc.create("https://example.com", null);

        RedirectResult result = svc.go(link.getCode());

        assertFalse(result.browserOpened());
        assertEquals(1, links.findByCode(link.getCode()).orElseThrow().getClickCount());
    }

    @Test
    void lastAllowedClickReportsLimitJustReached() {
        ShortLink link = service.create("https://example.com", 1);

        RedirectResult result = service.go(link.getCode());

        assertTrue(result.limitJustReached());
        assertTrue(result.browserOpened());
        assertEquals(1, notifications.findByUser(link.getOwnerUuid()).size());
    }

    @Test
    void goOnUnlimitedLinkCreatesNoNotification() {
        ShortLink link = service.create("https://example.com", null);

        service.go(link.getCode());
        service.go(link.getCode());

        assertTrue(notifications.findByUser(link.getOwnerUuid()).isEmpty());
    }

    @Test
    void listReturnsOnlyOwnLinks() {
        ShortLink first = service.create("https://first.example", null);
        userService.createNewUser();
        ShortLink second = service.create("https://second.example", null);

        List<ShortLink> my = service.listMyLinks();
        assertEquals(1, my.size());
        assertEquals(second.getCode(), my.get(0).getCode());

        userService.switchUser(first.getOwnerUuid());
        List<ShortLink> firsts = service.listMyLinks();
        assertEquals(1, firsts.size());
        assertEquals(first.getCode(), firsts.get(0).getCode());
    }

    @Test
    void foreignLinkInfoAndDeleteDenied() {
        ShortLink link = service.create("https://example.com", null);
        userService.createNewUser(); // теперь активен другой пользователь

        assertThrows(AccessDeniedException.class, () -> service.info(link.getCode()));
        assertThrows(AccessDeniedException.class, () -> service.delete(link.getCode()));
        assertTrue(links.findByCode(link.getCode()).isPresent()); // чужая ссылка не тронута
    }

    @Test
    void deleteOwnLinkRemovesIt() {
        ShortLink link = service.create("https://example.com", null);

        service.delete(link.getCode());

        assertTrue(links.findByCode(link.getCode()).isEmpty());
    }

    @Test
    void infoReturnsOwnLinkDetails() {
        ShortLink link = service.create("https://example.com", 3);

        ShortLink found = service.info(link.getCode());

        assertEquals(link.getCode(), found.getCode());
        assertEquals("https://example.com", found.getOriginalUrl());
        assertEquals(3, found.getMaxClicks());
    }

    @Test
    void infoOnExpiredLinkDeletesAndNotifies() {
        ShortLink link = service.create("https://example.com", null);
        UUID owner = link.getOwnerUuid();
        now.set(START + 60_000L);

        assertThrows(LinkUnavailableException.class, () -> service.info(link.getCode()));

        assertTrue(links.findByCode(link.getCode()).isEmpty());
        assertEquals(1, notifications.findByUser(owner).size());
        assertEquals(NotificationType.EXPIRED, notifications.findByUser(owner).get(0).getType());
    }
}