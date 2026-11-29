package com.linkshortener.integration;

import com.linkshortener.core.exception.AccessDeniedException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.generator.HashCodeGenerator;
import com.linkshortener.core.model.NotificationType;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.BrowserOpener;
import com.linkshortener.core.port.LinkRepository;
import com.linkshortener.core.port.NotificationRepository;
import com.linkshortener.core.port.UserRepository;
import com.linkshortener.core.service.CleanupService;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.LinkSettings;
import com.linkshortener.core.service.NotificationService;
import com.linkshortener.core.service.UserService;
import com.linkshortener.infra.persistence.JsonLinkRepository;
import com.linkshortener.infra.persistence.JsonNotificationRepository;
import com.linkshortener.infra.persistence.JsonUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Сквозные сценарии из ТЗ: реальные JSON-хранилища, реальный генератор, реальные сервисы. */
class LinkShortenerIntegrationTest {

    @TempDir
    Path tempDir;

    private final AtomicLong now = new AtomicLong(1_000_000L);
    private final BrowserOpener browser = url -> true;
    private final LinkSettings settings = new LinkSettings(60, 0, 2048);

    private LinkRepository linkRepo;
    private UserRepository userRepo;
    private NotificationRepository notifRepo;
    private UserService userService;
    private NotificationService notifService;
    private LinkService linkService;
    private CleanupService cleanupService;

    @BeforeEach
    void setUp() {
        linkRepo = new JsonLinkRepository(tempDir.resolve("links.json"));
        userRepo = new JsonUserRepository(tempDir.resolve("user.json"));
        notifRepo = new JsonNotificationRepository(tempDir.resolve("notifications.json"));
        userService = new UserService(userRepo, now::get);
        notifService = new NotificationService(notifRepo, now::get);
        linkService = new LinkService(linkRepo, userService, new HashCodeGenerator(6),
                settings, now::get, browser, notifService);
        cleanupService = new CleanupService(linkRepo, notifService, now::get);
    }

    @Test
    void sameUrlDifferentUsersGetUniqueCodes() {
        ShortLink first = linkService.create("https://example.com", null);
        userService.createNewUser();
        ShortLink second = linkService.create("https://example.com", null);

        assertNotEquals(first.getCode(), second.getCode());
        assertEquals(2, linkRepo.findAll().size());
    }

    @Test
    void limitExhaustionBlocksAndNotifies() {
        ShortLink link = linkService.create("https://example.com", 2);
        UUID owner = link.getOwnerUuid();

        linkService.go(link.getCode());
        linkService.go(link.getCode());

        assertThrows(LinkUnavailableException.class, () -> linkService.go(link.getCode()));
        assertEquals(1, notifService.findByUser(owner).size());
        assertEquals(NotificationType.LIMIT_REACHED, notifService.findByUser(owner).get(0).getType());
    }

    @Test
    void ttlCleanupRemovesExpiredAndNotifies() {
        ShortLink link = linkService.create("https://example.com", null);
        UUID owner = link.getOwnerUuid();
        now.set(now.get() + 60_000L); // TTL 60 c истёк

        assertEquals(1, cleanupService.cleanupExpired());

        assertTrue(linkRepo.findByCode(link.getCode()).isEmpty());
        assertEquals(NotificationType.EXPIRED, notifService.findByUser(owner).get(0).getType());
        // файл на диске тоже обновился
        assertTrue(new JsonLinkRepository(tempDir.resolve("links.json")).findByCode(link.getCode()).isEmpty());
    }

    @Test
    void ownerRightsEnforcedAcrossUsers() {
        ShortLink link = linkService.create("https://example.com", null);
        userService.createNewUser(); // активен другой пользователь

        assertThrows(AccessDeniedException.class, () -> linkService.info(link.getCode()));
        assertThrows(AccessDeniedException.class, () -> linkService.editMaxClicks(link.getCode(), 5));
        assertThrows(AccessDeniedException.class, () -> linkService.delete(link.getCode()));
        assertTrue(linkRepo.findByCode(link.getCode()).isPresent());
    }

    @Test
    void dataSurvivesRestart() {
        ShortLink created = linkService.create("https://example.com", 5);
        UUID owner = userService.getCurrentUserUuid();

        // "перезапуск": новые репозитории читают те же файлы с диска
        LinkRepository freshLinks = new JsonLinkRepository(tempDir.resolve("links.json"));
        UserRepository freshUsers = new JsonUserRepository(tempDir.resolve("user.json"));
        NotificationRepository freshNotifs = new JsonNotificationRepository(tempDir.resolve("notifications.json"));
        UserService freshUserService = new UserService(freshUsers, now::get);
        NotificationService freshNotifService = new NotificationService(freshNotifs, now::get);
        LinkService freshService = new LinkService(freshLinks, freshUserService, new HashCodeGenerator(6),
                settings, now::get, browser, freshNotifService);

        assertEquals(owner, freshUserService.getCurrentUserUuid());
        assertEquals(1, freshService.listMyLinks().size());
        assertTrue(freshService.go(created.getCode()).browserOpened());
        assertEquals(1, freshLinks.findByCode(created.getCode()).orElseThrow().getClickCount());
    }

    @Test
    void multipleLinksPerUserIsolated() {
        linkService.create("https://a.example", null);
        linkService.create("https://b.example", null);
        UUID firstUser = userService.getCurrentUserUuid();
        userService.createNewUser();
        linkService.create("https://c.example", null);

        assertEquals(1, linkService.listMyLinks().size()); // у нового — одна
        userService.switchUser(firstUser);
        assertEquals(2, linkService.listMyLinks().size()); // у первого — две
    }
}