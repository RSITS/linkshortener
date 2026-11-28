package com.linkshortener.core.generator;

import java.util.UUID;

public interface ShortCodeGenerator {
    String generate(String originalUrl, UUID ownerUuid, long createdAtMillis, int nonce);
}