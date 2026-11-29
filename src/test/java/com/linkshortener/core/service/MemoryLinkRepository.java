package com.linkshortener.core.service;

import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.LinkRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryLinkRepository implements LinkRepository {

    private final Map<String, ShortLink> links = new HashMap<>();

    @Override
    public Optional<ShortLink> findByCode(String code) {
        return Optional.ofNullable(links.get(code));
    }

    @Override
    public List<ShortLink> findByOwner(UUID ownerUuid) {
        return links.values().stream()
                .filter(l -> l.getOwnerUuid().equals(ownerUuid))
                .toList();
    }

    @Override
    public List<ShortLink> findAll() {
        return List.copyOf(links.values());
    }

    @Override
    public void save(ShortLink link) {
        links.put(link.getCode(), link);
    }

    @Override
    public boolean deleteByCode(String code) {
        return links.remove(code) != null;
    }
}