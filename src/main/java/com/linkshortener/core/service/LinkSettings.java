package com.linkshortener.core.service;

import com.linkshortener.core.exception.ValidationException;

public record LinkSettings(int ttlSeconds, int defaultMaxClicks, int maxUrlLength) {

    public LinkSettings {
        if (ttlSeconds <= 0) {
            throw new ValidationException("TTL должен быть положительным");
        }
        if (defaultMaxClicks < 0) {
            throw new ValidationException("Лимит по умолчанию не может быть отрицательным");
        }
        if (maxUrlLength <= 0) {
            throw new ValidationException("Максимальная длина URL должна быть положительной");
        }
    }
}