package com.linkshortener.core.service;

import com.linkshortener.core.exception.LinkNotFoundException;
import com.linkshortener.core.exception.LinkUnavailableException;
import com.linkshortener.core.exception.ValidationException;
import com.linkshortener.core.generator.ShortCodeGenerator;
import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.BrowserOpener;
import com.linkshortener.core.port.LinkRepository;
import com.linkshortener.core.validation.UrlValidator;

import java.util.UUID;
import java.util.function.LongSupplier;

public class LinkService {
    private final LinkRepository linkRepository;
    private final UserService userService;
    private final ShortCodeGenerator codeGenerator;
    private final LinkSettings settings;
    private final LongSupplier nowMillis;
    private final BrowserOpener browserOpener;
    private final NotificationService notificationService;

    public LinkService(LinkRepository linkRepository, UserService userService,
                       ShortCodeGenerator codeGenerator, LinkSettings settings,
                       LongSupplier nowMillis, BrowserOpener browserOpener,
                       NotificationService notificationService) {
        this.linkRepository = linkRepository;
        this.userService = userService;
        this.codeGenerator = codeGenerator;
        this.settings = settings;
        this.nowMillis = nowMillis;
        this.browserOpener = browserOpener;
        this.notificationService = notificationService;
    }

    public ShortLink create(String rawUrl, Integer maxClicks) {
        String url = UrlValidator.validate(rawUrl, settings.maxUrlLength());
        int limit = maxClicks != null ? maxClicks : settings.defaultMaxClicks();
        if (limit < 0) {
            throw new ValidationException("Лимит переходов не может быть отрицательным");
        }

        UUID owner = userService.ensureCurrentUser();
        long now = nowMillis.getAsLong();
        long expiresAt = now + settings.ttlSeconds() * 1000L;

        String code = generateFreeCode(url, owner, now);
        ShortLink link = new ShortLink(code, url, owner, now, expiresAt, limit);
        linkRepository.save(link);
        return link;
    }

    public RedirectResult go(String code) {
        ShortLink link = linkRepository.findByCode(code)
                .orElseThrow(() -> new LinkNotFoundException(code));

        long now = nowMillis.getAsLong();
        if (link.isExpired(now)) {
            if (linkRepository.deleteByCode(code)) {
                notificationService.notifyExpired(link.getOwnerUuid(), code);
            }
            throw new LinkUnavailableException("Срок действия ссылки истёк. Создайте новую ссылку.");
        }
        if (!link.isAvailable(now)) {
            throw new LinkUnavailableException("Лимит переходов исчерпан. Создайте новую ссылку.");
        }

        link.registerClick();
        linkRepository.save(link);
        boolean opened = browserOpener.open(link.getOriginalUrl());
        boolean limitJustReached = link.isLimitReached();
        if (limitJustReached) {
            notificationService.notifyLimitReached(link.getOwnerUuid(), code);
        }
        return new RedirectResult(link.getOriginalUrl(), opened, limitJustReached);
    }

    private String generateFreeCode(String url, UUID owner, long now) {
        for (int nonce = 0; nonce < 100; nonce++) {
            String candidate = codeGenerator.generate(url, owner, now, nonce);
            if (linkRepository.findByCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Не удалось подобрать свободный код за " + 100 + " попыток");
    }
}