package com.linkshortener.core.validation;

import com.linkshortener.core.exception.ValidationException;

import java.net.URI;
import java.net.URISyntaxException;


public final class UrlValidator {
    private UrlValidator() { }

    public static String validate(String rawUrl, int maxLength) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ValidationException("URL не может быть пустым");
        }
        String url = rawUrl.trim();
        if (url.length() > maxLength) {
            throw new ValidationException("URL длиннее " + maxLength + " символов");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new ValidationException("Некорректный синтаксис URL: " + url);
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new ValidationException("Поддерживаются только ссылки http:// и https://");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new ValidationException("В URL не указан домен, пример: https://example.com");
        }
        return url;
    }
}