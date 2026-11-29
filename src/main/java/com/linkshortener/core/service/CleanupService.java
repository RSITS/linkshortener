package com.linkshortener.core.service;

import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.LinkRepository;

import java.util.List;
import java.util.function.LongSupplier;

public class CleanupService {

    private final LinkRepository linkRepository;
    private final NotificationService notificationService;
    private final LongSupplier nowMillis;
    public CleanupService(LinkRepository linkRepository, NotificationService notificationService,
                          LongSupplier nowMillis) {
        this.linkRepository = linkRepository;
        this.notificationService = notificationService;
        this.nowMillis = nowMillis;
    }
    public int cleanupExpired() {
        long now = nowMillis.getAsLong();
        List<ShortLink> expired = linkRepository.findAll().stream()
                .filter(link -> link.isExpired(now))
                .toList();

        int removed = 0;
        for (ShortLink link : expired) {
            if (linkRepository.deleteByCode(link.getCode())) {
                notificationService.notifyExpired(link.getOwnerUuid(), link.getCode());
                removed++;
            }
        }
        return removed;
    }
}