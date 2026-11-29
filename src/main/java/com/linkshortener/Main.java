package com.linkshortener;

import com.linkshortener.core.exception.StorageException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.generator.HashCodeGenerator;
import com.linkshortener.core.generator.ShortCodeGenerator;
import com.linkshortener.core.port.BrowserOpener;
import com.linkshortener.core.port.LinkRepository;
import com.linkshortener.core.port.UserRepository;
import com.linkshortener.core.service.LinkService;
import com.linkshortener.core.service.LinkSettings;
import com.linkshortener.core.service.UserService;
import com.linkshortener.infra.browser.DesktopBrowserOpener;
import com.linkshortener.infra.config.AppConfig;
import com.linkshortener.infra.persistence.JsonLinkRepository;
import com.linkshortener.infra.persistence.JsonUserRepository;
import com.linkshortener.ui.cli.ConsoleApp;

import java.nio.file.Path;

public final class Main {

    public static void main(String[] args) {
        try {
            AppConfig config = new AppConfig();
            Path dataDir = Path.of(config.getStorageDir());

            LinkRepository linkRepository = new JsonLinkRepository(dataDir.resolve(config.getLinkStorageFile()));
            UserRepository userRepository = new JsonUserRepository(dataDir.resolve(config.getUserStorageFile()));
            // NotificationRepository подключим в М3 вместе с уведомлениями

            LinkSettings settings = new LinkSettings(
                    config.getTtlSeconds(), config.getDefaultMaxClicks(), config.getMaxUrlLength());
            UserService userService = new UserService(userRepository, System::currentTimeMillis);
            ShortCodeGenerator codeGenerator = new HashCodeGenerator(config.getCodeLength());
            BrowserOpener browserOpener = new DesktopBrowserOpener();
            LinkService linkService = new LinkService(
                    linkRepository, userService, codeGenerator, settings, System::currentTimeMillis, browserOpener);

            new ConsoleApp(linkService, config.getBaseUrl()).run();
        } catch (ValidationException | IllegalStateException | StorageException e) {
            System.err.println("Ошибка запуска: " + e.getMessage());
            System.exit(1);
        }
    }
}