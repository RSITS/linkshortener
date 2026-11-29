package com.linkshortener.core.model;

import com.linkshortener.core.exception.ValidationException;

import java.util.Objects;
import java.util.UUID;

public class ShortLink {

    private final String code;
    private final String originalUrl;
    private final UUID ownerUuid;
    private final long createdAtMillis;
    private final long expiresAtMillis;
    private int maxClicks;
    private int clickCount;
    private LinkStatus status;

    public ShortLink(String code, String originalUrl, UUID ownerUuid,
                     long createdAtMillis, long expiresAtMillis, int maxClicks) {
        this.code = Objects.requireNonNull(code, "code не может быть null");
        this.originalUrl = Objects.requireNonNull(originalUrl, "originalUrl не может быть null");
        this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid не может быть null");
        if (maxClicks < 0) {
            throw new ValidationException("Лимит переходов не может быть отрицательным");
        }
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = expiresAtMillis;
        this.maxClicks = maxClicks;
        this.clickCount = 0;
        this.status = LinkStatus.ACTIVE;
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    public boolean isLimitReached() {
        return maxClicks > 0 && clickCount >= maxClicks;
    }

    public boolean isAvailable(long nowMillis) {
        return status == LinkStatus.ACTIVE && !isExpired(nowMillis);
    }

    public void registerClick() {
        clickCount++;
        if (isLimitReached()) {
            status = LinkStatus.LIMIT_REACHED;
        }
    }

    public void setMaxClicks(int maxClicks) {
        if (maxClicks < 0) {
            throw new ValidationException("Лимит переходов не может быть отрицательным");
        }
        this.maxClicks = maxClicks;
        this.status = isLimitReached() ? LinkStatus.LIMIT_REACHED : LinkStatus.ACTIVE;
    }

    public String getCode() { return code; }
    public String getOriginalUrl() { return originalUrl; }
    public UUID getOwnerUuid() { return ownerUuid; }
    public long getCreatedAtMillis() { return createdAtMillis; }
    public long getExpiresAtMillis() { return expiresAtMillis; }
    public int getMaxClicks() { return maxClicks; }
    public int getClickCount() { return clickCount; }
    public LinkStatus getStatus() { return status; }
}