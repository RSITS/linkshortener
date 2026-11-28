package com.linkshortener;

import com.linkshortener.core.exception.StorageException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.port.LinkRepository;
import com.linkshortener.core.port.NotificationRepository;
import com.linkshortener.core.port.UserRepository;
import com.linkshortener.infra.config.AppConfig;
import com.linkshortener.infra.persistence.JsonLinkRepository;
import com.linkshortener.infra.persistence.JsonNotificationRepository;
import com.linkshortener.infra.persistence.JsonUserRepository;

import java.nio.file.Path;
import java.util.UUID;

public final class Main {

    public static void main(String[] args) {
        try {
            AppConfig config = new AppConfig();
            Path dataDir = Path.of(config.getStorageDir());

            LinkRepository links = new JsonLinkRepository(dataDir.resolve(config.getLinkStorageFile()));
            UserRepository users = new JsonUserRepository(dataDir.resolve(config.getUserStorageFile()));
            NotificationRepository notifications = new JsonNotificationRepository(
                    dataDir.resolve(config.getNotificationStorageFile()));

            // Временный smoke-check фундамента. На М2 заменим его запуском ConsoleApp (REPL).
            UUID current = users.load().getCurrentUserUuid();
            System.out.println("=== url-shortener-cli · проверка фундамента (M1) ===");
            System.out.printf("TTL: %d с | длина кода: %d | лимит по умолчанию: %s | маска: %s%n",
                    config.getTtlSeconds(), config.getCodeLength(),
                    config.getDefaultMaxClicks() == 0 ? "безлимит" : String.valueOf(config.getDefaultMaxClicks()),
                    config.getBaseUrl());
            System.out.printf("Каталог данных: %s%n", dataDir.toAbsolutePath());
            System.out.printf("Ссылок: %d | пользователей: %d | уведомлений у текущего: %d%n",
                    links.findAll().size(), users.load().getUsers().size(),
                    current == null ? 0 : notifications.findByUser(current).size());
            System.out.println("Текущий пользователь: " + (current == null ? "ещё не создан" : current));
            System.out.println("Фундамент готов. Команды и REPL подключим на шаге M2.");
        } catch (ValidationException | IllegalStateException | StorageException e) {
            System.err.println("Ошибка запуска: " + e.getMessage());
            System.exit(1);
        }
    }
}