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

    private static final int MAX_CODE_ATTEMPTS = 100;

    private final LinkRepository linkRepository;
    private final UserService userService;
    private final ShortCodeGenerator codeGenerator;
    private final LinkSettings settings;
    private final LongSupplier nowMillis;
    private final BrowserOpener browserOpener;

    public LinkService(LinkRepository linkRepository, UserService userService,
                       ShortCodeGenerator codeGenerator, LinkSettings settings,
                       LongSupplier nowMillis, BrowserOpener browserOpener) {
        this.linkRepository = linkRepository;
        this.userService = userService;
        this.codeGenerator = codeGenerator;
        this.settings = settings;
        this.nowMillis = nowMillis;
        this.browserOpener = browserOpener;
    }

    /** Создать короткую ссылку. maxClicks = null означает "взять лимит из настроек". */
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

    /** Перейти по короткому коду: проверки, учёт перехода, открытие браузера. */
    public RedirectResult go(String code) {
        ShortLink link = linkRepository.findByCode(code)
                .orElseThrow(() -> new LinkNotFoundException(code));

        long now = nowMillis.getAsLong();
        if (link.isExpired(now)) {
            // Ленивая проверка TTL: протухшую ссылку удаляем сразу, не дожидаясь планировщика (М3)
            linkRepository.deleteByCode(code);
            throw new LinkUnavailableException("Срок действия ссылки истёк. Создайте новую ссылку.");
        }
        if (!link.isAvailable(now)) {
            throw new LinkUnavailableException("Лимит переходов исчерпан. Создайте новую ссылку.");
        }

        link.registerClick();
        linkRepository.save(link);
        boolean opened = browserOpener.open(link.getOriginalUrl());
        return new RedirectResult(link.getOriginalUrl(), opened, link.isLimitReached());
    }

    /** Подбор свободного кода: занят -> увеличиваем nonce и генерируем заново. */
    private String generateFreeCode(String url, UUID owner, long now) {
        for (int nonce = 0; nonce < MAX_CODE_ATTEMPTS; nonce++) {
            String candidate = codeGenerator.generate(url, owner, now, nonce);
            if (linkRepository.findByCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Не удалось подобрать свободный код за " + MAX_CODE_ATTEMPTS + " попыток");
    }
}