package com.linkshortener.infra.persistence;

import com.linkshortener.core.model.ShortLink;
import com.linkshortener.core.port.LinkRepository;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class JsonLinkRepository implements LinkRepository {

    private final JsonFileStore store;
    private final Map<String, ShortLink> links = new LinkedHashMap<>();

    public JsonLinkRepository(Path file) {
        this.store = new JsonFileStore(file);
        ShortLink[] loaded = store.read(ShortLink[].class);
        if (loaded != null) {
            for (ShortLink link : loaded) {
                links.put(link.getCode(), link);
            }
        }
    }

    @Override
    public synchronized Optional<ShortLink> findByCode(String code) {
        return Optional.ofNullable(links.get(code));
    }

    @Override
    public synchronized List<ShortLink> findByOwner(UUID ownerUuid) {
        return links.values().stream()
                .filter(l -> l.getOwnerUuid().equals(ownerUuid))
                .toList();
    }

    @Override
    public synchronized List<ShortLink> findAll() {
        return List.copyOf(links.values());
    }

    @Override
    public synchronized void save(ShortLink link) {
        links.put(link.getCode(), link);
        store.write(links.values());
    }

    @Override
    public synchronized boolean deleteByCode(String code) {
        boolean removed = links.remove(code) != null;
        if (removed) {
            store.write(links.values());
        }
        return removed;
    }
}