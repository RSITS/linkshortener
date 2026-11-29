package com.linkshortener;

import com.linkshortener.core.exception.StorageException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.generator.HashCodeGenerator;
import com.linkshortener.core.generator.ShortCodeGenerator;
import com.linkshortener.core.port.BrowserOpener;
import com.linkshortener.core.port.LinkRepository;
import com.linkshortener.core.port.NotificationRepository;
import com.linkshortener.core.port.UserRepository;
import com.linkshortener.core.service.CleanupService;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.LinkSettings;
import com.linkshortener.core.service.NotificationService;
import com.linkshortener.core.service.UserService;
import com.linkshortener.infra.browser.DesktopBrowserOpener;
import com.linkshortener.infra.config.AppConfig;
import com.linkshortener.infra.persistence.JsonLinkRepository;
import com.linkshortener.infra.persistence.JsonNotificationRepository;
import com.linkshortener.infra.persistence.JsonUserRepository;
import com.linkshortener.infra.scheduler.TTLCleanupScheduler;
import com.linkshortener.ui.cli.ConsoleApp;
import java.nio.file.Path;

public final class Main {

    public static void main(String[] args) {
        try {
            AppConfig config = new AppConfig();
            Path dataDir = Path.of(config.getStorageDir());

            LinkRepository linkRepository = new JsonLinkRepository(dataDir.resolve(config.getLinkStorageFile()));
            UserRepository userRepository = new JsonUserRepository(dataDir.resolve(config.getUserStorageFile()));
            NotificationRepository notificationRepository =
                    new JsonNotificationRepository(dataDir.resolve(config.getNotificationStorageFile()));

            LinkSettings settings = new LinkSettings(
                    config.getTtlSeconds(), config.getDefaultMaxClicks(), config.getMaxUrlLength());
            UserService userService = new UserService(userRepository, System::currentTimeMillis);
            NotificationService notificationService =
                    new NotificationService(notificationRepository, System::currentTimeMillis);
            ShortCodeGenerator codeGenerator = new HashCodeGenerator(config.getCodeLength());
            BrowserOpener browserOpener = new DesktopBrowserOpener();
            LinkService linkService = new LinkService(
                    linkRepository, userService, codeGenerator, settings,
                    System::currentTimeMillis, browserOpener, notificationService);

            CleanupService cleanupService =
                    new CleanupService(linkRepository, notificationService, System::currentTimeMillis);
            TTLCleanupScheduler scheduler =
                    new TTLCleanupScheduler(cleanupService, config.getCleanupIntervalSeconds());

            scheduler.start();
            try {
                new ConsoleApp(linkService, notificationService, userService, config.getBaseUrl()).run();
            } finally {
                scheduler.stop();
            }
        } catch (ValidationException | IllegalStateException | StorageException e) {
            System.err.println("Ошибка запуска: " + e.getMessage());
            System.exit(1);
        }
    }
}