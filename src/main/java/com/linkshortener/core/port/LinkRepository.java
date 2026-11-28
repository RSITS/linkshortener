package com.linkshortener.core.port;

import com.linkshortener.core.model.ShortLink;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository {
    Optional<ShortLink> findByCode(String code);
    List<ShortLink> findByOwner(UUID ownerUuid);
    List<ShortLink> findAll();
    void save(ShortLink link);
    boolean deleteByCode(String code);
}